package com.appbuilder.app.core

import android.content.Context
import com.android.apksig.ApkSigner
import org.bouncycastle.asn1.x500.X500Name
import org.bouncycastle.cert.jcajce.JcaX509CertificateConverter
import org.bouncycastle.cert.jcajce.JcaX509v3CertificateBuilder
import org.bouncycastle.cert.X509v3CertificateBuilder
import org.bouncycastle.jce.provider.BouncyCastleProvider
import org.bouncycastle.operator.jcajce.JcaContentSignerBuilder
import java.io.File
import java.io.ObjectInputStream
import java.io.ObjectOutputStream
import java.io.Serializable
import java.math.BigInteger
import java.security.KeyPairGenerator
import java.security.PrivateKey
import java.security.Security
import java.security.cert.X509Certificate
import java.util.Date

/**
 * Generates one local, self-signed signing key the first time it is needed (same idea as Android
 * Studio's debug.keystore) and reuses it afterwards. A rebuilt APK can never keep the original
 * developer's signature — that is how Android's signing scheme works for every tool, not a
 * limitation specific to this app — so every rebuild here gets this app's own new signature.
 */
object SignerTool {
    init {
        if (Security.getProvider("BC") == null) Security.addProvider(BouncyCastleProvider())
    }

    private data class KeyBundle(val keyBytes: ByteArray, val certBytes: ByteArray) : Serializable

    private fun keyFile(ctx: Context) = File(ctx.filesDir, "signing_key.bin")

    private fun generate(ctx: Context): Pair<PrivateKey, X509Certificate> {
        val kpg = KeyPairGenerator.getInstance("RSA")
        kpg.initialize(2048)
        val kp = kpg.generateKeyPair()
        val subject = X500Name("CN=App Builder Local Build, O=App Builder, C=IQ")
        val now = Date()
        val notAfter = Date(now.time + 30L * 365 * 24 * 60 * 60 * 1000)
        val serial = BigInteger.valueOf(System.currentTimeMillis())
        val builder: X509v3CertificateBuilder = JcaX509v3CertificateBuilder(subject, serial, now, notAfter, subject, kp.public)
        val signer = JcaContentSignerBuilder("SHA256withRSA").build(kp.private)
        val cert = JcaX509CertificateConverter().getCertificate(builder.build(signer))

        val bundle = KeyBundle(kp.private.encoded, cert.encoded)
        ObjectOutputStream(keyFile(ctx).outputStream()).use { it.writeObject(bundle) }
        return kp.private to cert
    }

    fun getOrCreateKey(ctx: Context): Pair<PrivateKey, X509Certificate> {
        val f = keyFile(ctx)
        if (f.exists()) {
            try {
                ObjectInputStream(f.inputStream()).use { ois ->
                    val bundle = ois.readObject() as KeyBundle
                    val kf = java.security.KeyFactory.getInstance("RSA")
                    val priv = kf.generatePrivate(java.security.spec.PKCS8EncodedKeySpec(bundle.keyBytes))
                    val cf = java.security.cert.CertificateFactory.getInstance("X.509")
                    val cert = cf.generateCertificate(bundle.certBytes.inputStream()) as X509Certificate
                    return priv to cert
                }
            } catch (e: Exception) { f.delete() }
        }
        return generate(ctx)
    }

    fun certSha256(cert: X509Certificate): String {
        val md = java.security.MessageDigest.getInstance("SHA-256")
        return md.digest(cert.encoded).joinToString(":") { "%02X".format(it) }
    }

    /** Real v1/v2/v3 signing — the same apksig engine behind Android's own build tools. */
    fun sign(ctx: Context, unsignedApk: File, signedApk: File, minSdk: Int) {
        val (priv, cert) = getOrCreateKey(ctx)
        val signerConfig = ApkSigner.SignerConfig.Builder("apkeditor", priv, listOf(cert)).build()
        val signer = ApkSigner.Builder(listOf(signerConfig))
            .setInputApk(unsignedApk)
            .setOutputApk(signedApk)
            .setMinSdkVersion(minSdk.coerceAtLeast(26))
            .setV1SigningEnabled(true)
            .setV2SigningEnabled(true)
            .setV3SigningEnabled(true)
            .build()
        signer.sign()
    }
}
