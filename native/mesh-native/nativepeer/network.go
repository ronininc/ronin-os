package nativepeer

import (
	"encoding/json"
	"errors"
	"net"
	"regexp"
	"sync"

	"tailscale.com/net/netmon"
)

type NetworkSnapshot interface{ Snapshot() string }
type iface struct {
	Name      string   `json:"name"`
	Index     int      `json:"index"`
	MTU       int      `json:"mtu"`
	Addresses []string `json:"addresses"`
}

var networkMu sync.RWMutex
var androidNetwork NetworkSnapshot
var networkOnce sync.Once
var interfaceName = regexp.MustCompile(`^[a-zA-Z0-9_.-]{1,64}$`)

// InstallAndroidNetwork uses Android's ConnectivityManager snapshots instead of
// netlink, which is not available to ordinary Android app UIDs.
func InstallAndroidNetwork(source NetworkSnapshot) {
	networkMu.Lock()
	androidNetwork = source
	networkMu.Unlock()
	networkOnce.Do(func() { netmon.RegisterInterfaceGetter(androidInterfaces) })
}
func androidInterfaces() ([]netmon.Interface, error) {
	networkMu.RLock()
	source := androidNetwork
	networkMu.RUnlock()
	if source == nil {
		return nil, errors.New("Android network snapshot is unavailable")
	}
	return readInterfaces(source.Snapshot())
}
func readInterfaces(data string) ([]netmon.Interface, error) {
	if len(data) > 32768 {
		return nil, errors.New("Android network snapshot too large")
	}
	var clean []iface
	if err := json.Unmarshal([]byte(data), &clean); err != nil || len(clean) > 32 {
		return nil, errors.New("invalid Android network snapshot")
	}
	result := make([]netmon.Interface, 0, len(clean))
	for _, item := range clean {
		if !interfaceName.MatchString(item.Name) || len(item.Addresses) > 32 {
			continue
		}
		current := netmon.Interface{Interface: &net.Interface{Name: item.Name, Index: item.Index, MTU: item.MTU, Flags: net.FlagUp | net.FlagRunning}, AltAddrs: []net.Addr{}}
		for _, addr := range item.Addresses {
			ip, cidr, e := net.ParseCIDR(addr)
			if e == nil && !ip.IsUnspecified() {
				cidr.IP = ip
				current.AltAddrs = append(current.AltAddrs, cidr)
			}
		}
		if len(current.AltAddrs) > 0 {
			result = append(result, current)
		}
	}
	return result, nil
}
