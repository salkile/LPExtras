# Security Policy

## Reporting a vulnerability

We take security seriously and appreciate your help in keeping LPExtras safe. If you believe you have
found a security vulnerability, please report it responsibly.

**Do not** open a public issue for security vulnerabilities.

Instead, report it privately:

- Open a **private security advisory** via the
  [Security tab](https://github.com/salkile/LPExtras/security) of the repository (preferred), **or**
- Contact the maintainer directly through GitHub.

## What to include

To help us assess and respond to your report, please include:

- A clear description of the vulnerability.
- The affected version(s) of LPExtras.
- Steps to reproduce or a proof of concept (if possible).
- The impact of the vulnerability (what an attacker could do).
- Any relevant logs or error messages.

## What to expect

- We will acknowledge your report within a few business days.
- We will investigate and keep you informed of the progress.
- Once a fix is ready, we will coordinate a disclosure timeline with you.
- We will credit you for the discovery (unless you prefer to remain anonymous).

## Responsible disclosure

Please **do not** disclose the vulnerability publicly** before a fix has been released and you have
been notified. This gives us the opportunity to resolve the issue before it can be exploited.

## Scope

This policy applies to the LPExtras plugin, its build tooling, and the repository's GitHub Actions
workflows.

## Notes

- LPExtras is a server-side Minecraft plugin. The most sensitive area is the packet/reflection layer
  (NMS bridge) — please pay special attention to it in your reports.
- Do not report issues that require the attacker to already have server administration access; those
  are configuration concerns, not vulnerabilities.
