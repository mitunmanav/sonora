# Bound carriage returns in HTTP request lines
Status: resolved

`FileServer.readLine` limits only characters appended to the StringBuilder.
Carriage returns are discarded without being counted, so a client sending only
carriage returns can keep a worker reading indefinitely. Count bytes consumed
on each line, including discarded CR characters. Keep valid CRLF requests and
ordinary overlong-line rejection. Reproduce using a 20,000-CR input stream.

## Outcome

The regression failed before the fix. The parser now stops at byte 8193,
including CR bytes, and all existing FileServer tests pass. This bounds work
per line; it is not a whole-device performance measurement.
