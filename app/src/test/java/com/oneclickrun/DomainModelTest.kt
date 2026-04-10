package com.oneclickrun

import com.oneclickrun.data.service.CircularBuffer
import com.oneclickrun.domain.model.AuthMode
import com.oneclickrun.domain.model.ConnectionState
import com.oneclickrun.domain.model.SshConfig
import com.oneclickrun.domain.model.SshCredentials
import com.oneclickrun.domain.model.SshError
import org.junit.Assert.*
import org.junit.Test

class DomainModelTest {

    @Test
    fun testCircularBufferAppendsContentWithinCapacity() {
        val buffer = CircularBuffer(100)
        buffer.append("Line 1")
        buffer.append("Line 2")
        buffer.append("Line 3")

        val content = buffer.getContent()
        assertTrue(content.contains("Line 1"))
        assertTrue(content.contains("Line 2"))
        assertTrue(content.contains("Line 3"))
    }

    @Test
    fun testCircularBufferRespectsMaxCapacity() {
        val buffer = CircularBuffer(50)

        buffer.append("This is a very long line that should exceed the buffer capacity")
        buffer.append("Short line")

        val content = buffer.getContent()
        assertTrue(content.length <= 60)
    }

    @Test
    fun testCircularBufferClearEmptiesContent() {
        val buffer = CircularBuffer(100)
        buffer.append("Line 1")
        buffer.append("Line 2")

        buffer.clear()

        assertEquals("", buffer.getContent())
        assertEquals(0, buffer.getLineCount())
    }

    @Test
    fun testSshCredentialsEqualsWorksCorrectly() {
        val cred1 = SshCredentials("user", AuthMode.PASSWORD, "pass")
        val cred2 = SshCredentials("user", AuthMode.PASSWORD, "pass")
        val cred3 = SshCredentials("user", AuthMode.PASSWORD, "wrong")
        val cred4 = SshCredentials("other", AuthMode.PASSWORD, "pass")

        assertEquals(cred1, cred2)
        assertNotEquals(cred1, cred3)
        assertNotEquals(cred1, cred4)
    }

    @Test
    fun testSshCredentialsWithPrivateKey() {
        val keyData = "PRIVATE_KEY_DATA".toByteArray()
        val cred = SshCredentials(
            username = "user",
            authMode = AuthMode.PRIVATE_KEY,
            privateKey = keyData,
            privateKeyPassphrase = "passphrase"
        )

        assertEquals("user", cred.username)
        assertEquals(AuthMode.PRIVATE_KEY, cred.authMode)
        assertNull(cred.password)
        assertNotNull(cred.privateKey)
        assertEquals("passphrase", cred.privateKeyPassphrase)
    }

    @Test
    fun testSshConfigDefaultValues() {
        val config = SshConfig()

        assertEquals("192.168.1.1", config.host)
        assertEquals(22, config.port)
        assertEquals(10000, config.connectionTimeoutMs)
        assertEquals(30000, config.commandTimeoutMs)
        assertTrue(config.command.contains("mount -uw /mnt"))
    }

    @Test
    fun testConnectionStateDisconnected() {
        val disconnected = ConnectionState.Disconnected
        assertTrue(disconnected is ConnectionState.Disconnected)
    }

    @Test
    fun testConnectionStateConnecting() {
        val connecting = ConnectionState.Connecting
        assertTrue(connecting is ConnectionState.Connecting)
    }

    @Test
    fun testConnectionStateConnected() {
        val connected = ConnectionState.Connected
        assertTrue(connected is ConnectionState.Connected)
    }

    @Test
    fun testConnectionStateExecuting() {
        val executing = ConnectionState.Executing
        assertTrue(executing is ConnectionState.Executing)
    }

    @Test
    fun testConnectionStateError() {
        val error = ConnectionState.Error(SshError.Unknown("test"))
        assertTrue(error is ConnectionState.Error)
    }

    @Test
    fun testSshErrorNetworkUnreachable() {
        val error = SshError.NetworkUnreachable("unreachable")
        assertTrue(error is SshError.NetworkUnreachable)
    }

    @Test
    fun testSshErrorAuthenticationFailed() {
        val error = SshError.AuthenticationFailed("auth failed")
        assertTrue(error is SshError.AuthenticationFailed)
    }

    @Test
    fun testSshErrorTimeout() {
        val error = SshError.Timeout("timed out")
        assertTrue(error is SshError.Timeout)
    }

    @Test
    fun testSshErrorIoError() {
        val error = SshError.IoError("io error")
        assertTrue(error is SshError.IoError)
    }

    @Test
    fun testSshErrorUnknown() {
        val error = SshError.Unknown("unknown")
        assertTrue(error is SshError.Unknown)
    }

    @Test
    fun testAuthModeEnumValues() {
        assertEquals(2, AuthMode.values().size)
        assertEquals(AuthMode.PASSWORD, AuthMode.valueOf("PASSWORD"))
        assertEquals(AuthMode.PRIVATE_KEY, AuthMode.valueOf("PRIVATE_KEY"))
    }

    @Test
    fun testSshCredentialsHashCode() {
        val cred1 = SshCredentials("user", AuthMode.PASSWORD, "pass")
        val cred2 = SshCredentials("user", AuthMode.PASSWORD, "pass")

        assertEquals(cred1.hashCode(), cred2.hashCode())
    }

    @Test
    fun testCircularBufferLineCount() {
        val buffer = CircularBuffer(1000)
        assertEquals(0, buffer.getLineCount())

        buffer.append("Line 1")
        assertEquals(1, buffer.getLineCount())

        buffer.append("Line 2")
        assertEquals(2, buffer.getLineCount())

        buffer.clear()
        assertEquals(0, buffer.getLineCount())
    }
}
