package com.liskovsoft.sharedutils.okhttp;

import android.os.Build.VERSION;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.security.GeneralSecurityException;
import java.security.KeyStore;
import java.security.cert.CertificateException;
import java.security.cert.CertificateFactory;
import java.security.cert.X509Certificate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import javax.net.ssl.HttpsURLConnection;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLSocketFactory;
import javax.net.ssl.TrustManager;
import javax.net.ssl.TrustManagerFactory;
import javax.net.ssl.X509TrustManager;

/**
 * YouNew: checks the servers' certificates on Android 7.0 and older.<br/>
 * These versions lack root certificates that many servers use today, GitHub's downloads among them. A server is accepted if the
 * device's own list vouches for it, or the list inside the app (root-certificates.pem). Every other server is refused.
 */
public final class OldAndroidTrust {
    private static final String ROOTS_FILE = "/younew/root-certificates.pem";
    private static final String PEM_START = "-----BEGIN CERTIFICATE-----";
    private static final String PEM_END = "-----END CERTIFICATE-----";
    private static final int LAST_OLD_SDK = 24; // Android 7.0, 7.1 knows the needed roots
    private static X509TrustManager sTrustManager;
    private static SSLSocketFactory sSocketFactory;

    private OldAndroidTrust() {
    }

    /** Whether this Android version needs the list inside the app. */
    public static boolean isNeeded() {
        return VERSION.SDK_INT <= LAST_OLD_SDK;
    }

    /** Lets a plain connection use both lists too. Does nothing on newer Android versions, and for http. */
    public static void apply(HttpURLConnection connection) throws GeneralSecurityException, IOException {
        if (isNeeded() && connection instanceof HttpsURLConnection) {
            ((HttpsURLConnection) connection).setSSLSocketFactory(getSocketFactory());
        }
    }

    /** The checker that knows both lists. Made once, reading the certificates takes a moment on an old box. */
    static synchronized X509TrustManager getTrustManager() throws GeneralSecurityException, IOException {
        if (sTrustManager == null) {
            sTrustManager = new BothLists(createTrustManager(null), createTrustManager(loadRoots()));
        }

        return sTrustManager;
    }

    /** Makes the sockets whose servers are checked with both lists. */
    static synchronized SSLSocketFactory getSocketFactory() throws GeneralSecurityException, IOException {
        if (sSocketFactory == null) {
            SSLContext context = SSLContext.getInstance("TLSv1.2");
            context.init(null, new TrustManager[] {getTrustManager()}, null);
            sSocketFactory = new Tls12SocketFactory(context.getSocketFactory());
        }

        return sSocketFactory;
    }

    /** Reads the root certificates inside the app into a list that the system's checker understands. */
    private static KeyStore loadRoots() throws GeneralSecurityException, IOException {
        KeyStore roots = KeyStore.getInstance(KeyStore.getDefaultType());
        roots.load(null, null); // an empty one

        try (InputStream file = OldAndroidTrust.class.getResourceAsStream(ROOTS_FILE)) {
            if (file == null) {
                throw new IOException("Not in the app: " + ROOTS_FILE);
            }

            // One by one: old versions can't read a file that has notes between the certificates
            CertificateFactory factory = CertificateFactory.getInstance("X.509");
            String text = readText(file);
            int start = text.indexOf(PEM_START);

            while (start >= 0) {
                int end = text.indexOf(PEM_END, start) + PEM_END.length();
                byte[] root = text.substring(start, end).getBytes("US-ASCII");
                roots.setCertificateEntry("root" + start, factory.generateCertificate(new ByteArrayInputStream(root)));
                start = text.indexOf(PEM_START, end);
            }
        }

        if (roots.size() == 0) {
            throw new IOException("No certificates in " + ROOTS_FILE);
        }

        return roots;
    }

    /** Reads a whole text file. */
    private static String readText(InputStream file) throws IOException {
        ByteArrayOutputStream text = new ByteArrayOutputStream();
        byte[] buffer = new byte[8 * 1024];
        int length;

        while ((length = file.read(buffer)) != -1) {
            text.write(buffer, 0, length);
        }

        return text.toString("US-ASCII");
    }

    /** The system's checker for a list of root certificates. */
    private static X509TrustManager createTrustManager(KeyStore roots) throws GeneralSecurityException {
        TrustManagerFactory factory = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm());
        factory.init(roots); // null: the device's own list

        for (TrustManager manager : factory.getTrustManagers()) {
            if (manager instanceof X509TrustManager) {
                return (X509TrustManager) manager;
            }
        }

        throw new GeneralSecurityException("No certificate checker on this device");
    }

    /** Accepts a server if one of the two lists vouches for it. */
    private static final class BothLists implements X509TrustManager {
        private final X509TrustManager mDevice;
        private final X509TrustManager mApp;

        BothLists(X509TrustManager device, X509TrustManager app) {
            mDevice = device;
            mApp = app;
        }

        /** Throws if neither the device's list nor the app's vouches for the server. */
        @Override
        public void checkServerTrusted(X509Certificate[] chain, String authType) throws CertificateException {
            try {
                mDevice.checkServerTrusted(chain, authType);
            } catch (CertificateException notOnDevice) {
                try {
                    mApp.checkServerTrusted(chain, authType);
                } catch (CertificateException notInApp) {
                    throw notOnDevice;
                }
            }
        }

        /** The app is never a server: only the device's list counts. */
        @Override
        public void checkClientTrusted(X509Certificate[] chain, String authType) throws CertificateException {
            mDevice.checkClientTrusted(chain, authType);
        }

        /** The roots of both lists. */
        @Override
        public X509Certificate[] getAcceptedIssuers() {
            List<X509Certificate> issuers = new ArrayList<>();
            Collections.addAll(issuers, mDevice.getAcceptedIssuers());
            Collections.addAll(issuers, mApp.getAcceptedIssuers());

            return issuers.toArray(new X509Certificate[0]);
        }
    }
}
