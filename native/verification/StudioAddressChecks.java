package org.ronininc.kingmaker.pixel;
public final class StudioAddressChecks {
    private static int n;
    private static void check(boolean yes){n++;if(!yes)throw new AssertionError("Check "+n);}
    public static void main(String[] args){
        check("https://100.81.32.44:3413".equals(DockUrl.entered("100.81.32.44:3413").origin()));
        check("https://studio.mesh:3091".equals(DockUrl.sharedOrigin("Studio.Mesh:3091")));
        check("https://studio.mesh:8443".equals(DockUrl.sharedOrigin("https://studio.mesh:8443/pixel-assist")));
        check("https://studio.mesh".equals(DockUrl.sharedOrigin("studio.mesh:443")));
        check("https://[fd7a:115c:a1e0::42]:8443".equals(DockUrl.entered("[fd7a:115c:a1e0::42]:8443").origin()));
        check(DockUrl.entered("127.0.0.1:3413").state()==DockUrl.State.THIS_DEVICE);
        check(DockUrl.entered("http://[::1]:3413").state()==DockUrl.State.THIS_DEVICE);
        check(DockUrl.entered("https://[::ffff:127.0.0.1]:3413").state()==DockUrl.State.THIS_DEVICE);
        check(DockUrl.entered("http://100.81.32.44:3413").state()==DockUrl.State.HTTP_ONLY);
        check(DockUrl.origin("http://100.81.32.44:3413")==null);
        check(DockUrl.origin("100.81.32.44:3413")==null);
        check(DockUrl.origin("https://localhost.")==null);
        check(DockUrl.entered("0x7f000001").state()==DockUrl.State.INVALID);
        check(DockUrl.entered("127.000.0.1").state()!=DockUrl.State.READY);
        check(DockUrl.entered("studio.mesh:65536").state()==DockUrl.State.INVALID);
        check(DockUrl.entered("studio.mesh:").state()==DockUrl.State.INVALID);
        check(DockUrl.sharedOrigin("studio.mesh:8443/pixel-assist?pair=example")==null);
        check(DockUrl.sharedOrigin("https://name:pw@studio.mesh")==null);
        check(DockUrl.allowsPage("https://studio.mesh:8443/pixel-assist","https://studio.mesh:8443"));
        check(!DockUrl.allowsPage("https://studio.mesh/pixel-assist","https://studio.mesh:8443"));
        check(!DockUrl.allowsPage("https://studio.mesh:8443/pixel-assist?key=bad","https://studio.mesh:8443"));
        System.out.println(n+" Studio address and TLS boundary checks passed.");
    }
}
