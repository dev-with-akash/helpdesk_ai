# VPN Troubleshooting (Cannot connect or authentication failed)

Applies to: Acme Corporate VPN client on Windows, macOS and Linux (sample article - replace with your real procedure).

## Authentication failed
1. Confirm you can sign in to the company portal with the same username and password. If that fails too, your password may have expired - see "Password Reset and Account Lockout".
2. Check that the clock on your laptop is correct and set to automatic. Time drift breaks one-time codes (MFA).
3. Make sure you enter the current 6-digit code from your authenticator app, not an old one.
4. Accounts lock after 5 failed attempts for 15 minutes. Wait, then retry once.

## Connected but cannot reach internal sites
1. Disconnect and reconnect the VPN.
2. Flush DNS: on Windows run "ipconfig /flushdns"; on macOS run "sudo dscacheutil -flushcache".
3. Disable any third-party VPN, proxy or "secure DNS" browser setting.

## Still failing
Create a ticket and include the exact error message, your operating system, and whether you are on home Wi-Fi, mobile hotspot or office network.
