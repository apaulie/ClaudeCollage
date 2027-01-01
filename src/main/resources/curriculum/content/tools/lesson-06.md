## The mail analogy

Sending data across a network works a lot like sending a letter. To get a letter to someone, you need:

- **the building's street address**, so the carrier knows which building,
- **an apartment number**, so it reaches the right person inside the building,
- and, since nobody remembers street addresses, **a way to look up the address from a name**.

Networks use the same three ideas:

| Letter | Network | Example |
|---|---|---|
| street address | **IP address** | `192.168.1.20` |
| apartment number | **port** | `22` for SSH, `443` for HTTPS |
| looking up an address from a name | **DNS** | `lab` → `100.101.102.103` |

And the letter's contents follow some agreed format, so the reader understands it. For the web, that format is **HTTP**. This lesson takes each of the four in turn.

## IP addresses

Every device on a network has an **IP address** (IP is short for Internet Protocol). The common kind, **IPv4**, is four numbers from 0 to 255 separated by dots:

```text
192.168.1.20
```

Some address ranges are set aside for **private networks**, like your home. They never appear on the public internet, so every home can reuse them:

| Range | Where you'll see it |
|---|---|
| `192.168.0.0` to `192.168.255.255` | most home routers, including yours |
| `10.0.0.0` to `10.255.255.255` | bigger private networks, some containers |
| `172.16.0.0` to `172.31.255.255` | Docker's default networks |
| `127.0.0.1` | **localhost**: this very machine, talking to itself |
| `100.64.0.0` to `100.127.255.255` | a shared range Tailscale uses for your tailnet |

Your router has one **public** address that the internet sees, and hands out private addresses inside your home. When a device inside talks to the internet, the router swaps in its public address on the way out and swaps back on the way in. That's called **NAT** (network address translation). It's like an office mailroom: all outgoing mail carries the company's one street address, and the mailroom sorts replies back to the right desk.

See your own addresses:

```bash
ip -brief address
```

You'll see a line per network interface: `lo` (the loopback, `127.0.0.1`), your wired or wireless card with a `192.168...` address, and `tailscale0` with a `100...` address.

There's also **IPv6**, with much longer addresses like `fd7a:115c:a1e0::1`, made because the world ran out of IPv4 addresses. The ideas in this lesson are the same for both.

## Subnets and the /24

You'll often see an address written with a slash, like `192.168.100.0/24`. That describes a **subnet**: a block of addresses that are "local" to each other and can talk directly.

The number after the slash says how many of the 32 bits of the address are fixed. Each of the four numbers is 8 bits, so:

| Written | Fixed part | Addresses in the block |
|---|---|---|
| `/24` | the first three numbers | 256: `.0` to `.255` |
| `/16` | the first two numbers | 65,536 |
| `/32` | all four | just 1 address |

So `192.168.100.0/24` means "every address from `192.168.100.0` to `192.168.100.255`." Your pentest lab's containers live in a `/24` like that: same first three numbers, different last number.

Anything outside the local subnet gets sent to the **default gateway**, usually your router, which passes it along. `ip route` shows which one you're using; look for the line starting with `default via`.

> **Try it:** Run `ip -brief address` and `ip route` on your ThinkPad. Write down your main address, its `/` number, and your default gateway. How many addresses are in your home subnet?

## Ports: which program?

An IP address gets data to the right *machine*. But one machine runs many network programs at once: SSH, a web server, a database. The **port** says which one the data is for. It's a number from 0 to 65535.

A program that waits for connections **listens** on a port. Some well-known ones:

| Port | Used by |
|---|---|
| 22 | SSH |
| 53 | DNS |
| 80 | HTTP (the web, unencrypted) |
| 443 | HTTPS (the web, encrypted) |
| 5432 | PostgreSQL |
| 8080, 8088 | common picks for apps in development |

Ports below 1024 are "privileged": on Linux, a program needs root to listen on them. That's why development servers usually pick a port like 8080.

See what's listening on a machine:

```bash
sudo ss -tlnp
```

- `-t`: TCP connections (below).
- `-l`: only listening ones.
- `-n`: show numbers, not names.
- `-p`: show which process owns each (needs `sudo` to see other users' processes).

A line like `LISTEN 0 128 0.0.0.0:22 ... users:(("sshd",pid=811,...))` means sshd, PID 811, is waiting on port 22. The address before the colon matters too:

| Listening on | Who can connect |
|---|---|
| `127.0.0.1:5432` | only programs on this same machine |
| `0.0.0.0:22` | anyone who can reach any of this machine's addresses |
| `100.x.y.z:8088` | only connections arriving on that one address (say, over Tailscale) |

That's a quiet but important security setting. A database listening on `127.0.0.1` can't be reached from the network at all, firewall or not.

> **Try it:** On the 8300, run `sudo ss -tlnp`. Which ports are listening, and which program owns each? Which ones are on `127.0.0.1` only, and which on every address? Compare with what `sudo ufw status` says is allowed in.

## TCP and UDP, briefly

Data travels in small chunks called **packets**. Two main rules, or **protocols**, decide how programs use them:

| | TCP | UDP |
|---|---|---|
| Analogy | a phone call: connect first, then talk | a postcard: just send it |
| Sets up a connection first? | yes (a "handshake") | no |
| Lost packets resent? | yes, automatically | no |
| Arrives in order? | yes | not guaranteed |
| Used by | SSH, HTTP, databases | DNS lookups, video calls, games |

For almost everything in this course, it's TCP. When a page or a connection "hangs," it's often TCP waiting for a reply that isn't coming, usually because a firewall quietly drops the packets.

## DNS: names to addresses

Nobody types `142.250.190.78`. You type a **domain name** and the **Domain Name System (DNS)** looks up the address. It's the internet's phone book.

When you look up a name, the answer comes from the first place that has it:

1. `/etc/hosts`, a local file of name-to-address pairs you can edit yourself.
2. A cache of recent answers, kept by your system.
3. A **DNS resolver**, usually your router or your ISP's, which asks around the internet for you if it doesn't know.

Tailscale adds its own step: **MagicDNS** answers for the names of your own machines, which is why `ssh apaulie@lab` works without anyone registering "lab" anywhere public.

Look names up yourself:

```bash
dig samsonhq.net
dig +short samsonhq.net
getent hosts lab
```

`dig` shows the full answer, including which server answered and how long the answer may be cached (the **TTL**, time to live, in seconds). `+short` prints just the address. `getent hosts` asks the same way your programs do, so it includes `/etc/hosts` and Tailscale's MagicDNS, which `dig` can skip.

DNS holds several kinds of **records**. The ones you'll meet:

| Record | Points a name to | Example |
|---|---|---|
| `A` | an IPv4 address | `samsonhq.net` → `75.2.60.5` |
| `AAAA` | an IPv6 address | |
| `CNAME` | another name (an alias) | `www.samsonhq.net` → a Netlify name |
| `MX` | the mail servers for a domain | |
| `TXT` | free text, often for proving you own a domain | |

You set up an `A` record and a `CNAME` for your portfolio site. Now you know what they were.

A classic troubleshooting rule: **"it's always DNS."** When a name doesn't work but the address does, the problem is the lookup, not the connection.

> **Try it:** Run `dig +short samsonhq.net` and `dig +short www.samsonhq.net`. One gives an address straight away; the other goes through a CNAME first. Run `dig www.samsonhq.net` without `+short` and find the CNAME in the "ANSWER SECTION".

## HTTP: the web's request and response

**HTTP** (HyperText Transfer Protocol) is how browsers and web servers talk, and how most apps talk to each other. It's plain text, and it's always a pair: the client sends a **request**, the server sends back a **response**.

A request has a **method**, a **path**, some **headers**, and sometimes a **body**:

```text
GET /projects HTTP/1.1
Host: samsonhq.net
Accept: text/html
```

The common methods:

| Method | Means | Example |
|---|---|---|
| `GET` | give me this | load a page |
| `POST` | here's new data | submit a form, create a record |
| `PUT` | replace this with my version | update a whole record |
| `PATCH` | change part of this | update one field |
| `DELETE` | remove this | delete a record |

A response has a **status code**, headers and usually a body:

```text
HTTP/1.1 200 OK
Content-Type: text/html

<!DOCTYPE html> ...
```

The status code's first digit tells you the kind of answer:

| Code | Kind | Common ones |
|---|---|---|
| 2xx | it worked | `200 OK`, `201 Created`, `204 No Content` |
| 3xx | look somewhere else | `301 Moved Permanently`, `302 Found` |
| 4xx | **you** (the client) did something wrong | `400 Bad Request`, `401 Unauthorized`, `403 Forbidden`, `404 Not Found` |
| 5xx | **the server** broke | `500 Internal Server Error`, `502 Bad Gateway`, `503 Service Unavailable` |

That 4xx-versus-5xx split is worth remembering when debugging: a 404 means check your request; a 500 means check the server's logs. You'll design exactly these requests and responses in Module 3, Spring Boot.

**HTTPS** is HTTP inside an encrypted connection (TLS). The messages are the same; nobody in between can read or change them. The padlock in the browser means the server proved, with a certificate, that it really is the name you asked for. Caddy in front of ClaudeCollage handles that for you.

## curl: HTTP from the terminal

`curl` sends HTTP requests from the command line, which is perfect for checking a service without a browser:

```bash
curl https://samsonhq.net
curl -I https://samsonhq.net
curl -v https://samsonhq.net 2>&1 | head -30
curl -s -o /dev/null -w '%{http_code}\n' http://lab:8088
```

- Plain `curl` prints the response body.
- `-I` asks only for the headers (it sends a `HEAD` request).
- `-v` ("verbose") shows everything: the DNS lookup, the connection, the TLS handshake, the request it sent (lines starting with `>`) and the response headers (lines starting with `<`).
- The last one prints only the status code, which is handy in scripts: `200` means up.

Sending data, for when you build APIs:

```bash
curl -X POST http://localhost:8080/tools \
    -H 'Content-Type: application/json' \
    -d '{"name": "caliper-11"}'
```

`-X` sets the method, `-H` adds a header and `-d` sends a body.

> **Try it:** Run `curl -v https://samsonhq.net -o /dev/null` and find, in order: the IP address it connected to, the line where it sends `GET /`, and the status code in the response. Then `curl -I https://samsonhq.net/no-such-page`. What code comes back?

## Troubleshooting, layer by layer

When "it doesn't work," check from the bottom up. Each step only makes sense once the one before it passes:

| Step | Question | Command |
|---|---|---|
| 1 | Do I have an address and a route? | `ip -brief address`, `ip route` |
| 2 | Can I reach the machine at all? | `ping -c 3 lab` |
| 3 | Does the name turn into the right address? | `getent hosts lab`, `dig +short name` |
| 4 | Is the program listening on that port? | on the server: `sudo ss -tlnp` |
| 5 | Can I connect to that port from here? | `nc -zv lab 8088` |
| 6 | Does the program answer correctly? | `curl -v http://lab:8088` |
| 7 | What does the program say about it? | on the server: `journalctl -u NAME` |

It's like tracing a dead outlet: breaker, then the wire, then the outlet, then the device. You don't replace the device before checking the breaker.

A few patterns:

- `ping` works but `curl` says "connection refused": the machine is up but nothing is listening on that port (step 4).
- `curl` just hangs, then times out: a firewall is probably dropping the packets (check `ufw status`, step 5).
- `ping lab` fails but `ping` with the address works: DNS (step 3). It's always DNS.
- You get a `502 Bad Gateway`: a proxy like Caddy is up, but the app behind it isn't (step 7 on the app).

(One note: some machines block `ping` on purpose, so a failed ping alone doesn't prove the machine is down.)

## Key terms

- **IP address:** a device's address on a network, like `192.168.1.20`.
- **Private address / NAT:** addresses used only inside a home or office; the router translates them to its one public address.
- **Localhost (`127.0.0.1`):** the machine talking to itself.
- **Subnet (`/24`):** a block of addresses that are local to each other.
- **Default gateway:** where traffic for other networks is sent, usually the router.
- **Port:** a number that picks which program on a machine gets the data.
- **Listening:** a program waiting for connections on a port.
- **TCP / UDP:** connection-based and reliable / send-and-forget.
- **DNS:** the system that turns names into addresses.
- **A / CNAME record:** a name pointing to an address / to another name.
- **HTTP request / response:** the client's method, path and headers / the server's status code, headers and body.
- **Status code:** a three-digit result; 2xx worked, 4xx client error, 5xx server error.
- **HTTPS / TLS:** HTTP inside an encrypted, verified connection.

## Going further

- MIT, *The Missing Semester of Your CS Education*, lecture 5, "Command-line Environment", section on remote machines, and the Arch Wiki "Network configuration" page for `ip`, routes and DNS settings.
- MDN Web Docs, "An overview of HTTP" and "HTTP response status codes": the clearest reference for methods, headers and codes.
- The Debian Administrator's Handbook, chapter 8, "Basic Configuration", its network section, and `man ss`, `man dig` and `man curl` on your machines.
