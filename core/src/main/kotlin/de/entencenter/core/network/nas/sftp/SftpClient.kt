package de.entencenter.core.network.nas.sftp

import de.entencenter.core.network.nas.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.apache.sshd.client.SshClient
import org.apache.sshd.client.channel.ChannelSftp
import org.apache.sshd.client.hostkey.HostKeyVerifier
import org.apache.sshd.client.session.ClientSession
import org.apache.sshd.common.SftpConstants
import org.apache.sshd.sftp.client.SftpClient
import java.io.File
import java.io.FileInputStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.security.PublicKey
import java.util.concurrent.TimeUnit

class SftpClient {

    suspend fun connect(config: NasConfig, credential: NasCredential): SftpConnection =
        withContext(Dispatchers.IO) {
            val sshClient = SshClient.setUpInstance()
            sshClient.hostKeyVerifier = KnownHostsVerifier(config.knownHostsFile)
            sshClient.start()

            val connectFuture = sshClient.connect(config.username, config.host, config.port)
            val session: ClientSession = connectFuture.verify(config.timeoutMillis.toInt(), TimeUnit.MILLISECONDS).session

            when {
                credential.password?.isNotEmpty() == true -> {
                    session.authPassword(config.username, credential.password)
                        .verify(config.timeoutMillis.toInt(), TimeUnit.MILLISECONDS)
                }
                credential.privateKeyPath?.isNotEmpty() == true -> {
                    val keyStream = FileInputStream(credential.privateKeyPath)
                    try {
                        session.addIdentity(keyStream, credential.privateKeyPassphrase)
                    } finally {
                        keyStream.close()
                    }
                    session.auth().verify(config.timeoutMillis.toInt(), TimeUnit.MILLISECONDS)
                }
                else -> throw NasException("Keine SFTP-Authentifizierungsmethode konfiguriert", null)
            }

            val channel: ChannelSftp = session.createSftpChannel()
            channel.open().verify(config.timeoutMillis.toInt(), TimeUnit.MILLISECONDS)
            val sftp: SftpClient = channel.getSftpClient()

            SftpConnection(sshClient, session, channel, sftp)
        }

    private class KnownHostsVerifier(private val knownHostsFile: File?) : HostKeyVerifier {
        override fun verify(host: String, hostKey: String, serverKey: PublicKey): Boolean {
            if (knownHostsFile == null || !knownHostsFile.exists()) {
                return true
            }
            val content = knownHostsFile.readText()
            return content.lines().any { line ->
                line.contains(host) && line.contains(hostKey)
            }
        }
    }

    internal class SftpConnection(
        private val sshClient: SshClient,
        private val session: ClientSession,
        private val channel: ChannelSftp,
        private val sftp: SftpClient
    ) : NasConnection {

        override val isOpen: Boolean get() = session.isOpen

        override suspend fun listFiles(folder: NasFolder): List<NasFile> =
            withContext(Dispatchers.IO) {
                val entries = sftp.readdir(folder.path)
                entries.map { entry ->
                    val attrs = entry.getAttributes()
                    NasFile(
                        path = buildPath(folder.path, entry.getFilename()),
                        name = entry.getFilename(),
                        size = attrs.getSize(),
                        lastModified = attrs.getMtime()?.time ?: 0L,
                        isDirectory = attrs.isDirectory,
                        isSymlink = attrs.isSymbolicLink,
                        protocol = NasProtocol.SFTP
                    )
                }
            }

        override suspend fun getFile(path: String): NasFile =
            withContext(Dispatchers.IO) {
                val attrs = sftp.stat(path)
                NasFile(
                    path = path,
                    name = path.substringAfterLast('/'),
                    size = attrs.getSize(),
                    lastModified = attrs.getMtime()?.time ?: 0L,
                    isDirectory = attrs.isDirectory,
                    isSymlink = attrs.isSymbolicLink,
                    protocol = NasProtocol.SFTP
                )
            }

        override suspend fun getFolder(path: String): NasFolder =
            withContext(Dispatchers.IO) {
                sftp.stat(path)
                NasFolder(path = path, name = path.substringAfterLast('/'))
            }

        override suspend fun download(file: NasFile): InputStream =
            withContext(Dispatchers.IO) {
                sftp.read(file.path)
            }

        override suspend fun upload(file: NasFile, input: InputStream) =
            withContext(Dispatchers.IO) {
                val output: OutputStream = sftp.write(
                    file.path,
                    SftpConstants.WRITE or SftpConstants.CREAT or SftpConstants.TRUNC
                )
                try {
                    input.copyTo(output)
                } finally {
                    output.close()
                    input.close()
                }
            }

        override suspend fun exists(path: String): Boolean =
            withContext(Dispatchers.IO) {
                try {
                    sftp.stat(path)
                    true
                } catch (_: Exception) {
                    false
                }
            }

        override suspend fun mkdir(path: String) =
            withContext(Dispatchers.IO) {
                sftp.mkdir(path)
            }

        override suspend fun delete(path: String) =
            withContext(Dispatchers.IO) {
                sftp.rm(path)
            }

        override suspend fun rename(from: String, to: String) =
            withContext(Dispatchers.IO) {
                sftp.rename(from, to)
            }

        override suspend fun stream(file: NasFile): InputStream =
            download(file)

        override fun close() {
            try { channel.close() } catch (_: Exception) {}
            try { session.close() } catch (_: Exception) {}
            try { sshClient.stop() } catch (_: Exception) {}
        }

        private fun buildPath(parent: String, child: String): String {
            val p = parent.trimEnd('/')
            return if (p.isEmpty()) child else "$p/$child"
        }
    }
}
