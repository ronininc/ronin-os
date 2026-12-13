package org.ronininc.kingmaker.pixel;

import java.net.URI;

final class QwenModelFiles {
    static final String SHA256 = "c4a9b7289365ab80fe599b844b77ad253eb3c53fb0e5d963d699146a6f01255e";
    static final long BYTES = 1_597_922_856L;
    static final String MIME_FILE = "Qwen2.5-1.5B-Instruct_multi-prefill-seq_q8_ekv4096.litertlm";
    private static final String MODEL_PATH = "/litert-community/Qwen2.5-1.5B-Instruct/resolve/"
            + "60257f9f1d00ca1f24cc5ce3b829b4139be1ca2b/" + MIME_FILE;
    static final String MIRROR = "https://chutes.b-cdn.net" + MODEL_PATH;
    static final String ORIGIN = "https://huggingface.co" + MODEL_PATH;
    static boolean validRange(String value,long offset) {
        return ("bytes "+offset+"-"+(BYTES-1)+"/"+BYTES).equals(value);
    }
    private QwenModelFiles() {}
    static boolean allowed(URI u) {
        if (u == null || !"https".equalsIgnoreCase(u.getScheme()) || u.getRawUserInfo() != null
                || u.getFragment() != null || (u.getPort() != -1 && u.getPort() != 443)) return false;
        var h = u.getHost();
        if (h == null) return false;
        h = h.toLowerCase(java.util.Locale.ROOT);
        return h.equals("chutes.b-cdn.net") || h.equals("huggingface.co")
                || h.endsWith(".hf.co") || h.endsWith(".huggingface.co");
    }
    static boolean verified(long bytes, String hash) { return bytes == BYTES && SHA256.equals(hash); }
}
