package dev.dozyfj.pulsemessenger;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Base64;
import java.nio.charset.StandardCharsets;
import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.MessageDigest;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.SecureRandom;
import java.security.spec.ECGenParameterSpec;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.util.HashMap;
import java.util.Map;
import javax.crypto.Cipher;
import javax.crypto.KeyAgreement;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import org.json.JSONObject;

/**
 * Сквозное шифрование личных сообщений (текст).
 * Ключи: EC P-256 на каждый аккаунт, приватный ключ не покидает телефон, на сервер уходит только публичный.
 * Общий ключ пары: ECDH → SHA-256 → AES-256-GCM. Формат тела: "e2e1:" + base64(iv[12] || шифртекст+тег).
 * Если у собеседника ещё нет ключа (старая версия приложения) — сообщение уходит как раньше, без шифрования.
 */
final class E2E {
    static final String PREFIX = "e2e1:";
    private static final long PEER_CACHE_MS = 10 * 60 * 1000L;
    private static final Map<String, String> peerKeys = new HashMap<>();
    private static final Map<String, Long> peerTimes = new HashMap<>();
    private final SharedPreferences prefs;
    private final String owner;
    private KeyPair pair;

    E2E(Context context, String owner) {
        this.prefs = context.getSharedPreferences("e2e", Context.MODE_PRIVATE);
        this.owner = owner;
    }

    private synchronized KeyPair pair() throws Exception {
        if (this.pair != null) {
            return this.pair;
        }
        String priv = this.prefs.getString("priv." + this.owner, "");
        String pub = this.prefs.getString("pub." + this.owner, "");
        KeyFactory factory = KeyFactory.getInstance("EC");
        if (!priv.isEmpty() && !pub.isEmpty()) {
            this.pair = new KeyPair(factory.generatePublic(new X509EncodedKeySpec(Base64.decode(pub, Base64.NO_WRAP))),
                    factory.generatePrivate(new PKCS8EncodedKeySpec(Base64.decode(priv, Base64.NO_WRAP))));
            return this.pair;
        }
        KeyPairGenerator generator = KeyPairGenerator.getInstance("EC");
        generator.initialize(new ECGenParameterSpec("secp256r1"), new SecureRandom());
        this.pair = generator.generateKeyPair();
        this.prefs.edit()
                .putString("priv." + this.owner, Base64.encodeToString(this.pair.getPrivate().getEncoded(), Base64.NO_WRAP))
                .putString("pub." + this.owner, Base64.encodeToString(this.pair.getPublic().getEncoded(), Base64.NO_WRAP))
                .apply();
        return this.pair;
    }

    String publicKey() throws Exception {
        return Base64.encodeToString(pair().getPublic().getEncoded(), Base64.NO_WRAP);
    }

    /** Публикует свой публичный ключ на сервере (один раз для каждого сервера). */
    void ensureUploaded(PulseApi api, String server) throws Exception {
        String mine = publicKey();
        String marker = "up." + this.owner + "|" + server;
        if (mine.equals(this.prefs.getString(marker, ""))) {
            return;
        }
        api.request("/v1/keys", new JSONObject().put("key", mine));
        this.prefs.edit().putString(marker, mine).apply();
    }

    /** Публичный ключ собеседника или null, если он ещё не включил шифрование. */
    String peerKey(PulseApi api, String server, String name) {
        String cacheKey = this.owner + "|" + server + "|" + name;
        synchronized (peerKeys) {
            Long time = peerTimes.get(cacheKey);
            if (time != null && System.currentTimeMillis() - time < PEER_CACHE_MS) {
                return peerKeys.get(cacheKey);
            }
        }
        String key = null;
        try {
            key = api.request("/v1/keys?name=" + android.net.Uri.encode(name), null).optString("key", null);
        } catch (PulseApi.ApiError e) {
            if (e.code != 404) {
                return cachedPeer(cacheKey);
            }
        } catch (Exception e) {
            return cachedPeer(cacheKey);
        }
        synchronized (peerKeys) {
            peerKeys.put(cacheKey, key);
            peerTimes.put(cacheKey, System.currentTimeMillis());
        }
        return key;
    }

    private static String cachedPeer(String cacheKey) {
        synchronized (peerKeys) {
            return peerKeys.get(cacheKey);
        }
    }

    private SecretKeySpec shared(String peerPublic) throws Exception {
        PublicKey peer = KeyFactory.getInstance("EC").generatePublic(new X509EncodedKeySpec(Base64.decode(peerPublic, Base64.NO_WRAP)));
        PrivateKey mine = pair().getPrivate();
        KeyAgreement agreement = KeyAgreement.getInstance("ECDH");
        agreement.init(mine);
        agreement.doPhase(peer, true);
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        digest.update(agreement.generateSecret());
        digest.update("chatPuls-e2e1".getBytes(StandardCharsets.UTF_8));
        return new SecretKeySpec(digest.digest(), "AES");
    }

    String encrypt(String text, String peerPublic) throws Exception {
        byte[] iv = new byte[12];
        new SecureRandom().nextBytes(iv);
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.ENCRYPT_MODE, shared(peerPublic), new GCMParameterSpec(128, iv));
        byte[] sealed = cipher.doFinal(text.getBytes(StandardCharsets.UTF_8));
        byte[] out = new byte[iv.length + sealed.length];
        System.arraycopy(iv, 0, out, 0, iv.length);
        System.arraycopy(sealed, 0, out, iv.length, sealed.length);
        return PREFIX + Base64.encodeToString(out, Base64.NO_WRAP);
    }

    /** Расшифровка; null — если не получилось (собеседник сменил ключ, переустановил приложение и т.п.). */
    String decrypt(String body, String peerPublic) {
        if (peerPublic == null || !body.startsWith(PREFIX)) {
            return null;
        }
        try {
            byte[] data = Base64.decode(body.substring(PREFIX.length()), Base64.NO_WRAP);
            if (data.length < 13) {
                return null;
            }
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, shared(peerPublic), new GCMParameterSpec(128, data, 0, 12));
            return new String(cipher.doFinal(data, 12, data.length - 12), StandardCharsets.UTF_8);
        } catch (Exception e) {
            return null;
        }
    }
}
