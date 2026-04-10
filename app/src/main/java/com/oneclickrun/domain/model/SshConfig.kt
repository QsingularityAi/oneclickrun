package com.oneclickrun.domain.model

data class SshConfig(
    val host: String = "192.168.1.1",
    val port: Int = 22,
    val connectionTimeoutMs: Int = 10_000,
    val commandTimeoutMs: Int = 30_000,
    val command: String = "mount -uw /mnt && cd /mnt/7255 && ./qnn-sample-app --dms_config dms_config_dms_camera_paths_checked.json"
)
