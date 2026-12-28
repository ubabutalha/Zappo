package app.zappo;
import java.io.*; import java.net.*; import java.nio.charset.StandardCharsets; import java.security.*; import java.security.cert.*; import java.util.*;
import com.hierynomus.msdtyp.AccessMask; import com.hierynomus.msfscc.FileAttributes; import com.hierynomus.msfscc.fileinformation.*; import com.hierynomus.mssmb2.*; import com.hierynomus.smbj.*; import com.hierynomus.smbj.auth.AuthenticationContext; import com.hierynomus.smbj.connection.Connection; import com.hierynomus.smbj.session.Session; import com.hierynomus.smbj.share.*;
import com.jcraft.jsch.*; import org.apache.commons.net.ftp.*;

/** One file server. No Android classes in here, so it also runs in a plain Java test. */
abstract class Remote implements Closeable {
  static class Server { String id = "", type = "smb", host = "", user = "", pass = "", name = "", path = "", enc = "UTF-8", key = "", pin = ""; int port; boolean anon, active, implicit; int port() { return port > 0 ? port : type.equals("smb") ? 445 : type.equals("sftp") ? 22 : type.equals("ftps") && implicit ? 990 : 21; } }
  static class Entry { String name; boolean dir; long size; Entry(String n, boolean d, long s) { name = n; dir = d; size = s; } }
  static abstract class Stream extends InputStream { long total; @Override public int read() throws IOException { byte[] b = new byte[1]; int n; do n = read(b, 0, 1); while (n == 0); return n < 0 ? -1 : b[0] & 255; } }
  static class LoginException extends IOException { LoginException() { super("login"); } }
  static class IdentityException extends IOException { IdentityException() { super("identity"); } }
  static final int WAIT = 12000;
  final Server s; Remote(Server s) { this.s = s; }
  abstract List<Entry> list(String path) throws IOException; abstract Stream open(String path, long pos) throws IOException;
  static Remote connect(Server s) throws IOException { Remote r = s.type.equals("smb") ? new Smb(s) : s.type.equals("sftp") ? new Sftp(s) : new Ftp(s); try { r.start(); } catch (IOException | RuntimeException e) { try { r.close(); } catch (Exception x) { } throw e; } return r; }
  abstract void start() throws IOException;
  static String hash(byte[] b) { try { StringBuilder h = new StringBuilder(); for (byte x : MessageDigest.getInstance("SHA-256").digest(b)) h.append(String.format("%02x", x)); return h.toString(); } catch (GeneralSecurityException e) { throw new IllegalStateException(e); } }
  /** First contact remembers the server; later a different identity is refused before the password is sent. */
  static boolean known(Server s, byte[] id) { String h = hash(id); if (s.pin.isEmpty()) { s.pin = h; return true; } return s.pin.equals(h); }
  static boolean identity(Throwable e) { for (; e != null; e = e.getCause()) if (e instanceof IdentityException || String.valueOf(e.getMessage()).contains("zappo-identity")) return true; return false; }

  static class Smb extends Remote {
    SMBClient client; Connection con; Session ses; final Map<String, DiskShare> shares = new HashMap<>(); Smb(Server s) { super(s); }
    void start() throws IOException {
      client = new SMBClient(SmbConfig.builder().withTimeout(WAIT, java.util.concurrent.TimeUnit.MILLISECONDS).withSoTimeout(0).build()); con = client.connect(s.host, s.port());
      String u = s.user, d = ""; int k = u.indexOf('\\'); if (k >= 0) { d = u.substring(0, k); u = u.substring(k + 1); }
      try { ses = con.authenticate(s.anon || u.isEmpty() ? AuthenticationContext.guest() : new AuthenticationContext(u, s.pass.toCharArray(), d)); } catch (SMBApiException e) { throw new LoginException(); }
    }
    static String[] split(String p) { p = p.replaceAll("^/+|/+$", ""); int k = p.indexOf('/'); return k < 0 ? new String[]{p, ""} : new String[]{p.substring(0, k), p.substring(k + 1).replace('/', '\\')}; }
    synchronized DiskShare share(String n) throws IOException { DiskShare d = shares.get(n); if (d == null || !d.isConnected()) { Share x = ses.connectShare(n); if (!(x instanceof DiskShare)) throw new IOException("share"); shares.put(n, d = (DiskShare) x); } return d; }
    List<Entry> list(String path) throws IOException {
      List<Entry> r = new ArrayList<>(); String[] p = split(path);
      try {
        if (p[0].isEmpty()) { for (com.rapid7.client.dcerpc.mssrvs.dto.NetShareInfo0 x : new com.rapid7.client.dcerpc.mssrvs.ServerService(com.rapid7.client.dcerpc.transport.SMBTransportFactories.SRVSVC.getTransport(ses)).getShares0()) if (!x.getNetName().endsWith("$")) r.add(new Entry(x.getNetName(), true, 0)); return r; }
        for (FileIdBothDirectoryInformation f : share(p[0]).list(p[1])) { String n = f.getFileName(); if (n.equals(".") || n.equals("..")) continue; r.add(new Entry(n, (f.getFileAttributes() & FileAttributes.FILE_ATTRIBUTE_DIRECTORY.getValue()) != 0, f.getEndOfFile())); }
      } catch (RuntimeException e) { throw new IOException(e); } return r;
    }
    Stream open(String path, long pos) throws IOException {
      String[] p = split(path);
      try {
        com.hierynomus.smbj.share.File f = share(p[0]).openFile(p[1], EnumSet.of(AccessMask.GENERIC_READ), null, SMB2ShareAccess.ALL, SMB2CreateDisposition.FILE_OPEN, null); long size = f.getFileInformation(FileStandardInformation.class).getEndOfFile();
        return new Stream() { long at = pos; { total = size; } @Override public int read(byte[] b, int o, int n) throws IOException { if (n == 0) return 0; if (at >= total) return -1; try { int k = f.read(b, at, o, n); if (k > 0) at += k; return k; } catch (RuntimeException e) { throw new IOException(e); } } @Override public void close() { try { f.close(); } catch (RuntimeException e) { } } };
      } catch (RuntimeException e) { throw new IOException(e); }
    }
    public void close() { try { if (con != null) con.close(true); } catch (Exception e) { } if (client != null) client.close(); }
  }

  static class Ftp extends Remote {
    Ftp(Server s) { super(s); }
    void start() throws IOException { quit(login()); }
    FTPClient login() throws IOException {
      FTPClient c;
      if (s.type.equals("ftps")) try {
        javax.net.ssl.SSLContext x = javax.net.ssl.SSLContext.getInstance("TLS"); x.init(null, new javax.net.ssl.TrustManager[]{new javax.net.ssl.X509TrustManager() { public void checkClientTrusted(X509Certificate[] c, String a) throws CertificateException { throw new CertificateException(); } public void checkServerTrusted(X509Certificate[] c, String a) throws CertificateException { if (!known(s, c[0].getEncoded())) throw new CertificateException("zappo-identity"); } public X509Certificate[] getAcceptedIssuers() { return new X509Certificate[0]; } }}, null);
        FTPSClient f = new FTPSClient(s.implicit, x); f.setEndpointCheckingEnabled(false); c = f;
      } catch (GeneralSecurityException e) { throw new IOException(e); } else c = new FTPClient();
      c.setConnectTimeout(WAIT); c.setDefaultTimeout(WAIT); c.setDataTimeout(java.time.Duration.ofMillis(WAIT)); c.setControlEncoding(s.enc); c.setBufferSize(1 << 16);
      try {
        c.connect(s.host, s.port()); c.setSoTimeout(WAIT); if (!FTPReply.isPositiveCompletion(c.getReplyCode())) throw new IOException("refused");
        if (!c.login(s.anon ? "anonymous" : s.user, s.anon ? "zappo@" : s.pass)) throw new LoginException();
        if (c instanceof FTPSClient) { ((FTPSClient) c).execPBSZ(0); ((FTPSClient) c).execPROT("P"); }
        if (s.enc.equals("UTF-8")) c.sendCommand("OPTS UTF8 ON"); c.setFileType(FTP.BINARY_FILE_TYPE); if (s.active) c.enterLocalActiveMode(); else c.enterLocalPassiveMode(); return c;
      } catch (IOException e) { quit(c); if (identity(e)) throw new IdentityException(); throw e; }
    }
    static void quit(FTPClient c) { try { c.disconnect(); } catch (IOException e) { } }
    List<Entry> list(String path) throws IOException {
      FTPClient c = login(); try { if (!path.isEmpty() && !c.changeWorkingDirectory(path)) throw new IOException("folder"); FTPFile[] l = c.hasFeature("MLST") ? c.mlistDir() : c.listFiles(); if (!FTPReply.isPositiveCompletion(c.getReplyCode())) throw new IOException(c.getReplyString());
        List<Entry> r = new ArrayList<>(); for (FTPFile f : l) if (f != null && !f.getName().equals(".") && !f.getName().equals("..") && !f.getName().isEmpty()) r.add(new Entry(f.getName(), f.isDirectory(), Math.max(0, f.getSize()))); return r; } finally { quit(c); }
    }
    Stream open(String path, long pos) throws IOException {
      FTPClient c = login();
      try { String z = c.getSize(path); long size = -1; try { size = Long.parseLong(z.trim()); } catch (RuntimeException e) { } long n0 = size; c.setRestartOffset(pos); InputStream in = c.retrieveFileStream(path); if (in == null) throw new FileNotFoundException(path);
        return new Stream() { { total = n0; } @Override public int read(byte[] b, int o, int n) throws IOException { return in.read(b, o, n); } @Override public void close() { quit(c); } };
      } catch (IOException e) { quit(c); throw e; }
    }
    public void close() { }
  }

  static class Sftp extends Remote {
    com.jcraft.jsch.Session ses; Sftp(Server s) { super(s); }
    void start() throws IOException {
      boolean[] changed = {false};
      try {
        JSch j = new JSch(); if (!s.key.isEmpty()) j.addIdentity("zappo", s.key.getBytes(StandardCharsets.UTF_8), null, s.pass.isEmpty() ? null : s.pass.getBytes(StandardCharsets.UTF_8));
        ses = j.getSession(s.user, s.host, s.port());
        ses.setHostKeyRepository(new HostKeyRepository() { public int check(String h, byte[] k) { if (known(s, k)) return OK; changed[0] = true; return CHANGED; } public void add(HostKey k, UserInfo u) { } public void remove(String h, String t) { } public void remove(String h, String t, byte[] k) { } public String getKnownHostsRepositoryID() { return "zappo"; } public HostKey[] getHostKey() { return new HostKey[0]; } public HostKey[] getHostKey(String h, String t) { return new HostKey[0]; } });
        ses.setConfig("StrictHostKeyChecking", "yes"); ses.setConfig("PreferredAuthentications", s.key.isEmpty() ? "password,keyboard-interactive" : "publickey"); if (s.key.isEmpty()) ses.setPassword(s.pass); ses.setServerAliveInterval(15000); ses.connect(WAIT);
      } catch (JSchException e) { if (changed[0]) throw new IdentityException(); String m = String.valueOf(e.getMessage()); if (m.contains("Auth") || m.contains("USERAUTH") || m.contains("privatekey") || m.contains("passphrase")) throw new LoginException(); throw new IOException(e); }
    }
    ChannelSftp channel() throws IOException { try { ChannelSftp c = (ChannelSftp) ses.openChannel("sftp"); c.connect(WAIT); return c; } catch (JSchException e) { throw new IOException(e); } }
    static String glob(String p) { return p.replaceAll("([\\\\*?])", "\\\\$1"); }
    List<Entry> list(String path) throws IOException {
      ChannelSftp c = channel(); try { List<Entry> r = new ArrayList<>(); for (Object o : c.ls(path.isEmpty() ? "." : glob(path))) { ChannelSftp.LsEntry e = (ChannelSftp.LsEntry) o; String n = e.getFilename(); if (n.equals(".") || n.equals("..")) continue; SftpATTRS a = e.getAttrs(); if (a.isLink()) try { a = c.stat(glob(path + "/" + n)); } catch (SftpException x) { continue; } r.add(new Entry(n, a.isDir(), a.getSize())); } return r; } catch (SftpException e) { throw new IOException(e); } finally { c.disconnect(); }
    }
    Stream open(String path, long pos) throws IOException {
      ChannelSftp c = channel(); try { long size = c.stat(glob(path)).getSize(); InputStream in = c.get(glob(path), (SftpProgressMonitor) null, pos); return new Stream() { { total = size; } @Override public int read(byte[] b, int o, int n) throws IOException { return in.read(b, o, n); } @Override public void close() { c.disconnect(); } }; } catch (SftpException e) { c.disconnect(); throw new IOException(e); }
    }
    public void close() { if (ses != null) ses.disconnect(); }
  }
}
