// Package controlbridge wraps ONLY the Headscale client coordination protocol
// in standard RFC 6455 WebSockets. It does not proxy arbitrary TCP destinations.
package controlbridge

import (
	"bufio"
	"context"
	"crypto/sha256"
	"crypto/subtle"
	"encoding/base64"
	"errors"
	"fmt"
	"io"
	"net"
	"net/http"
	"net/netip"
	"net/url"
	"strconv"
	"strings"
	"time"

	"github.com/coder/websocket"
)

const Path = "/ronin/headscale/control-v1"
const protocol = "tailscale-control-protocol"
const handshake = "X-Tailscale-Handshake"

type Authorize func(ctx context.Context, bearer string) bool

// Server dispatches public client protocol requests only to a fixed loopback
// Headscale listener. Host auth must be a live device entitlement, not a shared key.
func Server(origin netip.AddrPort, authorize Authorize) (http.Handler, error) {
	if !origin.Addr().IsLoopback() || origin.Port() == 0 || authorize == nil {
		return nil, errors.New("fixed local origin and authorization required")
	}
	slots := make(chan struct{}, 32)
	return http.HandlerFunc(func(w http.ResponseWriter, r *http.Request) {
		if r.Method != http.MethodGet || r.URL.Path != Path || r.URL.RawQuery != "" || r.URL.RawPath != "" || r.Header.Get("Origin") != "" {
			http.NotFound(w, r)
			return
		}
		select {
		case slots <- struct{}{}:
			defer func() { <-slots }()
		default:
			http.Error(w, "Busy", 503)
			return
		}
		auth, ok := strings.CutPrefix(r.Header.Get("Authorization"), "Bearer ")
		if !ok || len(auth) < 32 || len(auth) > 512 || !authorize(r.Context(), auth) {
			http.Error(w, "Unauthorized", 401)
			return
		}
		ws, err := websocket.Accept(w, r, &websocket.AcceptOptions{CompressionMode: websocket.CompressionDisabled})
		if err != nil {
			return
		}
		defer ws.CloseNow()
		ctx, cancel := context.WithTimeout(r.Context(), 15*time.Minute)
		defer cancel()
		stream := websocket.NetConn(ctx, ws, websocket.MessageBinary)
		defer stream.Close()
		_ = stream.SetReadDeadline(time.Now().Add(6 * time.Second))
		limit := &io.LimitedReader{R: stream, N: 8192}
		b := bufio.NewReader(limit)
		req, err := http.ReadRequest(b)
		if err != nil || req.ContentLength != 0 || len(req.TransferEncoding) != 0 || req.URL.IsAbs() || req.URL.RawPath != "" {
			return
		}
		p := req.URL.Path
		t := (&net.Dialer{Timeout: 4 * time.Second})
		var request *http.Request
		switch {
		case req.Method == http.MethodGet && p == "/key":
			ver, e := strconv.Atoi(req.URL.Query().Get("v"))
			if e != nil || ver < 1 || ver > 10000 || req.URL.RawQuery != "v="+strconv.Itoa(ver) {
				return
			}
			request, _ = http.NewRequestWithContext(ctx, http.MethodGet, "http://"+origin.String()+"/key?v="+strconv.Itoa(ver), nil)
			request.Close = true
		case req.Method == http.MethodPost && p == "/ts2021" && req.URL.RawQuery == "" && req.Header.Get("Upgrade") == protocol:
			h := req.Header.Values(handshake)
			if len(h) != 1 || len(h[0]) > 1024 {
				return
			}
			raw, e := base64.StdEncoding.DecodeString(h[0])
			if e != nil || len(raw) < 16 {
				return
			}
			request, _ = http.NewRequestWithContext(ctx, http.MethodPost, "http://"+origin.String()+"/ts2021", nil)
			request.Header.Set(handshake, h[0])
			request.Header.Set("Upgrade", protocol)
			request.Header.Set("Connection", "Upgrade")
		default:
			return
		}
		// Never accept already pipelined bytes at the boundary.
		if b.Buffered() != 0 {
			return
		}
		upstream, err := t.DialContext(ctx, "tcp", origin.String())
		if err != nil {
			return
		}
		defer upstream.Close()
		_ = upstream.SetDeadline(time.Now().Add(8 * time.Second))
		if request.Write(upstream) != nil {
			return
		}
		up := bufio.NewReader(upstream)
		response, err := http.ReadResponse(up, request)
		if err != nil {
			return
		}
		_ = stream.SetDeadline(time.Now().Add(8 * time.Second))
		if p == "/key" {
			defer response.Body.Close()
			if response.StatusCode != 200 {
				return
			}
			key, e := io.ReadAll(io.LimitReader(response.Body, 4097))
			if e != nil || len(key) > 4096 {
				return
			}
			fmt.Fprintf(stream, "HTTP/1.1 200 OK\r\nContent-Length: %d\r\nContent-Type: application/json\r\nConnection: close\r\n\r\n", len(key))
			_, _ = stream.Write(key)
			return
		}
		if response.StatusCode != 101 || response.Header.Get("Upgrade") != protocol {
			return
		}
		if _, err = io.WriteString(stream, "HTTP/1.1 101 Switching Protocols\r\nConnection: Upgrade\r\nUpgrade: "+protocol+"\r\n\r\n"); err != nil {
			return
		}
		_ = stream.SetDeadline(time.Time{})
		_ = upstream.SetDeadline(time.Now().Add(15 * time.Minute))
		done := make(chan struct{}, 1)
		go func() { _, _ = io.Copy(upstream, stream); done <- struct{}{} }()
		returned := make(chan struct{}, 1)
		go func() { _, _ = io.Copy(stream, up); returned <- struct{}{} }()
		select {
		case <-done:
		case <-returned:
		case <-ctx.Done():
		}
		_ = upstream.Close()
		_ = ws.CloseNow()
	}), nil
}

// Dialer is limited to the synthetic control origin configured on this native
// node; it will not silently forward or dial arbitrary hostnames.
func Dialer(address, endpoint string, client *http.Client, lease func() string) (func(context.Context, string, string) (net.Conn, error), error) {
	a, err := netip.ParseAddrPort(address)
	if err != nil || !a.Addr().IsLoopback() || a.Port() == 0 || lease == nil {
		return nil, errors.New("invalid control profile")
	}
	u, err := url.Parse(endpoint)
	if err != nil || u.Scheme != "wss" || u.Hostname() == "" || u.User != nil || u.Path != Path || u.RawPath != "" || u.RawQuery != "" || u.Fragment != "" || u.ForceQuery {
		return nil, errors.New("invalid mesh gateway URL")
	}
	if client == nil {
		client = http.DefaultClient
	}
	restricted := *client
	restricted.CheckRedirect = func(*http.Request, []*http.Request) error { return http.ErrUseLastResponse }
	return func(ctx context.Context, network, target string) (net.Conn, error) {
		if (network != "tcp" && network != "tcp4") || target != address {
			return nil, errors.New("disabled external control dial")
		}
		token := lease()
		if len(token) < 32 || len(token) > 512 || strings.ContainsAny(token, "\r\n") {
			return nil, errors.New("missing current device lease")
		}
		ws, resp, e := websocket.Dial(ctx, endpoint, &websocket.DialOptions{HTTPClient: &restricted, CompressionMode: websocket.CompressionDisabled, HTTPHeader: http.Header{"Authorization": {"Bearer " + token}}})
		if e != nil {
			if resp != nil {
				return nil, fmt.Errorf("gateway rejected control connection (HTTP %d)", resp.StatusCode)
			}
			return nil, errors.New("mesh gateway unavailable")
		}
		return websocket.NetConn(context.Background(), ws, websocket.MessageBinary), nil
	}, nil
}

// EqualTestLease is only for an isolated QA gateway. Production uses the
// revocable Launcher device entitlement verifier behind Authorize instead.
func EqualTestLease(expected, got string) bool {
	a, b := sha256.Sum256([]byte(expected)), sha256.Sum256([]byte(got))
	return subtle.ConstantTimeCompare(a[:], b[:]) == 1
}
