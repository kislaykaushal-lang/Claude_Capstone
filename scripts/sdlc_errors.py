"""Error classification and secret redaction shared by the CLI and the hooks."""
import re

MAX_TRANSIENT_ATTEMPTS = 3

_PERMISSION = re.compile(
    r"\b(401|403)\b|permission denied|access denied|unauthori[sz]ed|forbidden|"
    r"authentication|not logged in|requires authentication",
    re.I,
)
_TRANSIENT = re.compile(
    r"\b(429|502|503|504)\b|timed? ?out|ECONNRESET|ECONNREFUSED|network|rate.?limit|"
    r"service unavailable|temporarily unavailable|agent crash",
    re.I,
)
_SECRETS = [
    (re.compile(r"-----BEGIN [A-Z ]*PRIVATE KEY-----.*?-----END [A-Z ]*PRIVATE KEY-----", re.S), "[REDACTED]"),
    (re.compile(r"\b(gh[pousr]_[A-Za-z0-9]{20,}|github_pat_\w{20,}|sk-[A-Za-z0-9_-]{20,}|AKIA[0-9A-Z]{16})"), "[REDACTED]"),
    (re.compile(r"\b(Bearer|Basic)\s+[A-Za-z0-9._~+/=-]{8,}", re.I), r"\1 [REDACTED]"),
    (re.compile(r"(://[^/\s:@]+:)[^@\s/]+@"), r"\1[REDACTED]@"),
    (re.compile(r"((?:token|secret|password|passwd|api[_-]?key)[\w-]*[\"']?\s*[=:]\s*)[\"']?[^\s\"',]+", re.I), r"\1[REDACTED]"),
]


def redact(text):
    for pattern, replacement in _SECRETS:
        text = pattern.sub(replacement, text)
    return text


def classify(message):
    if _PERMISSION.search(message):
        return "permission"
    if _TRANSIENT.search(message):
        return "transient"
    return "other"
