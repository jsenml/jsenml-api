# Security Policy

## Supported Versions

Security fixes are released for the latest minor version of the current major version line:

| Version | Supported |
|---------|-----------|
| `1.x`   | yes       |

## Reporting a Vulnerability

If you believe you have found a security issue in **`jsenml-api`**, please **do not open a public GitHub Issue**. Report
it privately via [GitHub Security Advisories][advisories] ("Report a vulnerability" on the Security tab).

Please include:

- version of the library and Java runtime,
- sample code or a minimal reproduction, including the input (SenML pack) that triggers the problem,
- details explaining the vulnerability and its impact.

You can expect an acknowledgement within 7 days. Fixes are prepared privately and released together with a published
advisory that credits the reporter, unless they prefer to stay anonymous.

## Scope

In scope are flaws of the model and its logic, for example:

- denial of service from a crafted pack passed to builders, `resolve` or `SenmlTextFormat`,
- validation bypass in `resolve`, so a pack that violates RFC 8428 is accepted as valid,
- incorrect results of `resolve` that can be exploited (numeric precision, time computation),
- immutability or thread-safety violations of the model.

## Not considered a security issue

- **Java deserialization of untrusted data.** The model is `Serializable`, as documented. Deserializing data from an
  untrusted source with `ObjectInputStream` is the responsibility of the application, which should use an
  `ObjectInputFilter`.
- **Parsing of JSON or CBOR.** `jsenml-api` contains no serialization code. Issues in the formats belong to the
  repositories of the modules that implement them, such as `jsenml-gson` or `jsenml-jackson` of the
  [`jsenml` GitHub organization][organization].
- Misconfiguration or misuse in applications, e.g. skipping `resolve` for packs received from the network.
- Vulnerabilities in upstream libraries or the Java runtime that are not caused by this project.

[advisories]: https://github.com/jsenml/jsenml-api/security/advisories/new
[organization]: https://github.com/jsenml
