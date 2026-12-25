package nativepeer

import (
	"io"
	"net/http"
	"net/http/httptest"
	"net/netip"
	"strings"
	"testing"
)

func TestProfile(t *testing.T) {
	for _, x := range []struct {
		control, node, destination string
		allow                      bool
	}{
		{"https://mesh.example.test", "ronin-pixel", "100.64.0.3:8443", true},
		{"https://mesh.example.test", "ronin-pixel", "[fd7a:115c:a1e0::3]:8443", true},
		{"http://mesh.example.test", "ronin-pixel", "100.64.0.3:8443", false},
		{"https://evil@mesh.example.test", "ronin-pixel", "100.64.0.3:8443", false},
		{"https://mesh.example.test/?secret=key", "ronin-pixel", "100.64.0.3:8443", false},
		{"https://mesh.example.test", "ronin-pixel", "127.0.0.1:8443", false},
		{"https://mesh.example.test", "ronin-pixel", "8.8.8.8:8443", false},
		{"https://mesh.example.test", "ronin-pixel", "100.64.0.3:0", false},
	} {
		_, err := profile(x.control, x.node, x.destination)
		if (err == nil) != x.allow {
			t.Errorf("unexpected profile outcome for %q, %q", x.control, x.destination)
		}
	}
}

// A picture turn is one request with the words and the picture inside it. The
// words-only turn keeps its small limit, so a picture can never slip into it.
func TestPictureTurnIsOneBoundedRequest(t *testing.T) {
	session := strings.Repeat("s", 40)
	var seen []string
	studio := httptest.NewServer(http.HandlerFunc(func(w http.ResponseWriter, r *http.Request) {
		body, _ := io.ReadAll(r.Body)
		if r.Method != http.MethodPost || r.URL.Path != "/api/mobile/kingmaker/turn" ||
			r.Header.Get("Authorization") != "Bearer "+session || r.Header.Get("Content-Type") != "application/json" {
			t.Errorf("unexpected request %s %s", r.Method, r.URL.Path)
		}
		seen = append(seen, string(body))
		io.WriteString(w, `{"mesh":true}`)
	}))
	defer studio.Close()
	peer := &Peer{client: studio.Client(), target: netip.MustParseAddrPort(strings.TrimPrefix(studio.URL, "http://"))}

	for _, size := range []int{1, 8193, 400_000, maxPictureTurn} {
		seen = nil
		body := strings.Repeat("a", size)
		if reply, err := peer.PictureTurn(body, session); err != nil || reply != `{"mesh":true}` {
			t.Fatalf("a %d byte picture turn was refused: %v", size, err)
		}
		if len(seen) != 1 || seen[0] != body {
			t.Fatalf("a %d byte picture turn did not arrive whole and once", size)
		}
	}
	seen = nil
	if _, err := peer.PictureTurn(strings.Repeat("a", maxPictureTurn+1), session); err == nil {
		t.Error("an oversized picture turn was accepted")
	}
	if _, err := peer.PictureTurn("", session); err == nil {
		t.Error("an empty picture turn was accepted")
	}
	if _, err := peer.PictureTurn("a", "short"); err == nil {
		t.Error("a picture turn without a full session was accepted")
	}
	if _, err := peer.Turn(strings.Repeat("a", 8193), session); err == nil {
		t.Error("the words-only turn no longer has its 8 KB limit")
	}
	if len(seen) != 0 {
		t.Errorf("%d refused turns still reached the Studio", len(seen))
	}
}
