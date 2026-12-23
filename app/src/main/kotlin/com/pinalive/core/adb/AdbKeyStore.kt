package com.pinalive.core.adb

import org.bouncycastle.cert.jcajce.JcaX509CertificateConverter
import org.bouncycastle.cert.jcajce.JcaX509v3CertificateBuilder
import org.bouncycastle.jce.provider.BouncyCastleProvider
import org.bouncycastle.operator.jcajce.JcaContentSignerBuilder
import java.io.File
import java.math.BigInteger
import java.security.KeyFactory
import java.security.KeyPairGenerator
import java.security.PrivateKey
import java.security.SecureRandom
import java.security.Security
import java.security.cert.Certificate
import java.security.cert.CertificateFactory
import java.security.spec.PKCS8EncodedKeySpec
import java.util.Date
import javax.security.auth.x500.X500Principal

/**
 * ADB kimlik anahtarı + sertifikası. Cihaz pinalive'i pairing'de bu sertifikayla tanır,
 * bu yüzden KALICI olmalı (her açılışta yeniden üretilirse pairing bozulur) → dosyaya yazılır.
 *
 * Cert üretimi BouncyCastle ile (sun.security.x509 JDK modül çakışmasını önler).
 */
class AdbKeyStore(filesDir: File) {

    private val keyFile = File(filesDir, "adb_key.pk8")
    private val certFile = File(filesDir, "adb_cert.der")

    val privateKey: PrivateKey
    val certificate: Certificate

    init {
        if (keyFile.exists() && certFile.exists()) {
            privateKey = loadPrivateKey()
            certificate = loadCertificate()
        } else {
            val (key, cert) = generate()
            privateKey = key
            certificate = cert
            keyFile.writeBytes(key.encoded)
            certFile.writeBytes(cert.encoded)
        }
    }

    private fun generate(): Pair<PrivateKey, Certificate> {
        val pair = KeyPairGenerator.getInstance("RSA").apply {
            initialize(KEY_SIZE, SecureRandom())
        }.generateKeyPair()

        val now = Date()
        val notAfter = Date(now.time + VALIDITY_MS)
        val subject = X500Principal(SUBJECT)
        val serial = BigInteger.valueOf(System.nanoTime())

        val builder = JcaX509v3CertificateBuilder(subject, serial, now, notAfter, subject, pair.public)
        val signer = JcaContentSignerBuilder(ALGORITHM)
            .setProvider(PROVIDER)
            .build(pair.private)
        val cert = JcaX509CertificateConverter()
            .setProvider(PROVIDER)
            .getCertificate(builder.build(signer))
        return pair.private to cert
    }

    private fun loadPrivateKey(): PrivateKey =
        KeyFactory.getInstance("RSA").generatePrivate(PKCS8EncodedKeySpec(keyFile.readBytes()))

    private fun loadCertificate(): Certificate =
        certFile.inputStream().use { CertificateFactory.getInstance("X.509").generateCertificate(it) }

    companion object {
        private const val KEY_SIZE = 2048
        private const val ALGORITHM = "SHA512withRSA"
        private const val SUBJECT = "CN=pinalive"
        private const val VALIDITY_MS = 10L * 365 * 24 * 60 * 60 * 1000 // ~10 yıl
        private const val PROVIDER = BouncyCastleProvider.PROVIDER_NAME

        init {
            if (Security.getProvider(PROVIDER) == null) {
                Security.addProvider(BouncyCastleProvider())
            }
        }
    }
}
