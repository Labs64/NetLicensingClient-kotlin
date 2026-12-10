package com.labs64.netlicensing.provider.auth

class UsernamePasswordAuthentication(
    override val username: String,
    override val password: String,
) : Authentication
