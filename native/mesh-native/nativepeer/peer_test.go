package nativepeer

import "testing"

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
