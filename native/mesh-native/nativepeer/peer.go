// Package nativepeer provides the app-local part of a Ronin mesh node.
// The caller must obtain the one-use grant from authenticated Launcher enrollment.
package nativepeer

import (
	"context"
	"errors"
	"io"
	"net"
	"net/http"
	"net/netip"
	"net/url"
	"orosolu-mesh-proof/controlbridge"
	"os"
	"regexp"
	"strings"
	"time"

	"tailscale.com/tsnet"
)

var nodeName = regexp.MustCompile(`^ronin-[a-z0-9-]{1,50}[a-z0-9]$`)
var meshIPv4 = netip.MustParsePrefix("100.64.0.0/10")
var meshIPv6 = netip.MustParsePrefix("fd7a:115c:a1e0::/48")

type Peer struct {
	node    *tsnet.Server
	client  *http.Client
	target  netip.AddrPort
	address string
}

func profile(control, hostname, service string) (netip.AddrPort, error) {
	invalid := errors.New("invalid Ronin mesh profile")
	u, e := url.Parse(control)
	if e != nil || u.Scheme != "https" || u.Hostname() == "" || u.User != nil ||
		(u.Path != "" && u.Path != "/") || u.Fragment != "" || u.RawQuery != "" || u.ForceQuery ||
		!nodeName.MatchString(hostname) {
		return netip.AddrPort{}, invalid
	}
	a, e := netip.ParseAddrPort(service)
	if e != nil || a.Port() == 0 || (!meshIPv4.Contains(a.Addr()) && !meshIPv6.Contains(a.Addr())) {
		return netip.AddrPort{}, invalid
	}
	return a, nil
}

// DeviceLease must return a short-lived, revocable Launcher entitlement;
// cloud gateway authentication is independent of the Headscale registration key.
type DeviceLease interface{ Current() string }

// OpenViaGateway starts or resumes an independent node over the standard WSS
// bridge. The virtual address is intercepted in-process; no port is opened
// on Android and no device-wide VPN or extra client app is used.
func OpenViaGateway(endpoint, hostname, service, stateDir, oneUseGrant string, lease DeviceLease) (*Peer, error) {
	if lease == nil {
		return nil, errors.New("missing Launcher device lease")
	}
	gateway, e := url.Parse(endpoint)
	if e != nil {
		return nil, errors.New("invalid gateway endpoint")
	}
	target, e := profile("https://"+gateway.Host, hostname, service)
	if e != nil {
		return nil, e
	}
	const virtual = "127.0.0.1:28189"
	dial, e := controlbridge.Dialer(virtual, endpoint, nil, lease.Current)
	if e != nil {
		return nil, e
	}
	return openPeer("http://"+virtual, hostname, target, stateDir, oneUseGrant, dial)
}

func openPeer(control, hostname string, target netip.AddrPort, stateDir, oneUseGrant string, dial func(context.Context, string, string) (net.Conn, error)) (*Peer, error) {
	var err error
	if stateDir == "" {
		return nil, errors.New("missing private mesh state directory")
	}
	if err = os.MkdirAll(stateDir, 0700); err != nil {
		return nil, errors.New("cannot create private mesh state")
	}
	quiet := func(string, ...any) {}
	node := &tsnet.Server{Dir: stateDir, Hostname: hostname, ControlURL: control, SystemDial: dial, AuthKey: oneUseGrant, Logf: quiet, UserLogf: quiet}
	ctx, cancel := context.WithTimeout(context.Background(), 30*time.Second)
	defer cancel()
	s, err := node.Up(ctx)
	if err != nil || len(s.TailscaleIPs) == 0 {
		node.Close()
		return nil, errors.New("mesh enrollment or reconnect did not complete")
	}
	t := &http.Transport{DialContext: node.Dial}
	c := &http.Client{Transport: t, Timeout: 65 * time.Second, CheckRedirect: func(*http.Request, []*http.Request) error { return http.ErrUseLastResponse }}
	return &Peer{node: node, client: c, target: target, address: s.TailscaleIPs[0].String()}, nil
}

// Turn reaches only the assigned mesh peer. The scoped application session is
// separate from membership and must be validated by the Studio service.
func (p *Peer) Turn(body, scopedSession string) (string, error) {
	if len(body) == 0 || len(body) > 8192 {
		return "", errors.New("invalid mesh request")
	}
	return p.request(http.MethodPost, "/api/mobile/kingmaker/turn", body, scopedSession)
}

// maxPictureTurn holds one 8,000,000 byte picture as base64, its JSON escapes
// and the words. The phone keeps the same limit in StudioMesh.java.
const maxPictureTurn = 11_500_000

// PictureTurn is Turn for words that carry one phone picture in the same body,
// so both arrive together or not at all. Turn keeps its small limit.
func (p *Peer) PictureTurn(body, scopedSession string) (string, error) {
	if len(body) == 0 || len(body) > maxPictureTurn {
		return "", errors.New("invalid mesh request")
	}
	return p.request(http.MethodPost, "/api/mobile/kingmaker/turn", body, scopedSession)
}
func (p *Peer) Check(scopedSession string) (string, error) {
	return p.request(http.MethodGet, "/api/mobile/kingmaker/status", "", scopedSession)
}
func (p *Peer) request(method, route, body, scopedSession string) (string, error) {
	if len(scopedSession) < 32 || len(scopedSession) > 4096 || strings.ContainsAny(scopedSession, "\r\n") {
		return "", errors.New("invalid mesh session")
	}
	r, err := http.NewRequest(method, "http://"+p.target.String()+route, strings.NewReader(body))
	if err != nil {
		return "", errors.New("invalid mesh request")
	}
	r.Header.Set("Authorization", "Bearer "+scopedSession)
	r.Header.Set("Content-Type", "application/json")
	s, err := p.client.Do(r)
	if err != nil {
		return "", errors.New("assigned Studio did not answer over the mesh")
	}
	defer s.Body.Close()
	b, err := io.ReadAll(io.LimitReader(s.Body, 65537))
	if err != nil || len(b) > 65536 || s.StatusCode != 200 {
		return "", errors.New("Studio denied or returned an invalid reply")
	}
	return string(b), nil
}
func (p *Peer) Close() { p.client.CloseIdleConnections(); p.node.Close() }

// NodeAddress reports the control-plane address of this actual enrolled peer.
func (p *Peer) NodeAddress() string { return p.address }
