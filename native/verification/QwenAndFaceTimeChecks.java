package org.ronininc.kingmaker.pixel;
public final class QwenAndFaceTimeChecks {
    private static void check(boolean value){if(!value)throw new AssertionError();}
    public static void main(String[] args){
        check(QwenModelFiles.allowed(java.net.URI.create(QwenModelFiles.MIRROR)));
        check(QwenModelFiles.allowed(java.net.URI.create("https://us.aws.cdn.hf.co/file?signature=example")));
        check(!QwenModelFiles.allowed(java.net.URI.create("http://chutes.b-cdn.net/path")));
        check(!QwenModelFiles.allowed(java.net.URI.create("https://evil.test@chutes.b-cdn.net/path")));
        check(!QwenModelFiles.allowed(java.net.URI.create("https://chutes.b-cdn.net.evil.test/path")));
        check(!QwenModelFiles.allowed(java.net.URI.create("https://us.aws.cdn.hf.co:444/path")));
        check(!QwenModelFiles.allowed(java.net.URI.create("https://us.aws.cdn.hf.co/file#private")));
        check(QwenModelFiles.verified(QwenModelFiles.BYTES,QwenModelFiles.SHA256));
        check(!QwenModelFiles.verified(QwenModelFiles.BYTES-1,QwenModelFiles.SHA256));
        check(!QwenModelFiles.verified(QwenModelFiles.BYTES,"wrong"));
        check(FaceTimeLink.parse("https://facetime.apple.com/join#v=1")==null);
        check(FaceTimeLink.parse("https://facetime.apple.com/join#v=1&p=example&k=sample")!=null);
        check(FaceTimeLink.parse("https://facetime.apple.com@evil.test/join?k=sample")==null);
        check(FaceTimeLink.parse("https://facetime.apple.com/join.evil?k=sample")==null);
        System.out.println("14 checks passed for Qwen source/integrity gates and FaceTime link scope");
    }
}
