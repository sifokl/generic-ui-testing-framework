# Authoring contract and validation boundary

The approved example in [the specification](../spec.md) is the canonical five-instruction input. DSL version `"0.1"` selects this experimental grammar independently of the framework's SemVer release. This document describes the future schema without implementing it.

| Object | Required fields and cardinality |
| --- | --- |
| Document | Exactly `version` (string constant `"0.1"`) and `suite` (one mapping). |
| Suite | String `id`, string `name`, array `scenarios` with minItems and maxItems both 1. |
| Scenario | String `id`, string `name`, array `steps` with at least one item. |
| Step | String `id`, string `name`, array `instructions` with at least one item. |
| Instruction | An object with exactly one key from the four below. Its value is a mapping. |
| `navigate` | Only `url` (literal absolute HTTP/S URL string). |
| `input` | Only `locator` and `value` (literal string, including an empty string). |
| `click` | Only `locator`. |
| `assert` | Only `type` (string constant `URL`), `operator` (string constant `EQ`) and `expected` (literal absolute HTTP/S URL string). |
| Locator | Only `id` (nonblank literal string denoting an HTML ID). |

All object levels are closed. Identity fields must be nonblank. Suite IDs are scoped to the file, scenario IDs to the suite and step IDs to the scenario. Equal names are allowed. Identifiers are compared as supplied, case-sensitively, without trimming. Positions in diagnostics start at 1. No expansion or evaluation of a literal occurs.

```yaml
- assert:
    type: URL
    operator: EQ
    expected: "http://localhost:8080/me"
```

## From bytes to an executable definition

1. **Select one input.** Picocli supplies exactly one path token. Resolve relative to the invocation working directory, normalize and resolve the selected filesystem path, check that the resolved target is a readable regular file, then open it once for bounded reading. Allow absolute local paths and symlinks resolving to an authorized regular file. In restricted deployments authorize the resolved target inside the operator's filesystem boundary and open the checked target, guarding link replacement where the platform supports it. OS access rights apply. Missing, unreadable, directories, devices, invalid paths or a change preventing a safe open give a file diagnostic. No directory traversal from one definition to another, URL fetching, stdin fallback, glob or argument-file expansion. No implicit second file based on the suffix or document contents.
2. **Read the entire YAML stream safely.** Use SnakeYAML Engine's low-level events, source marks and YAML 1.2 JSON scalar resolution. Consume through stream end, require a single nonempty document and retain only the JSON-compatible mapping/sequence/scalar subset. Preserve quoted strings, resolved string vs number vs boolean vs null and sequence order. Reject non-string or complex map keys, explicit executable/custom tags, anchors/aliases, merges and non-JSON constructs before construction. Standard data tags, if supported, must resolve only to their JSON primitive/container type. No custom object loader, polymorphic binding, environment resolver or tag constructors. Count mapping keys on insertion using decoded strings, so differently quoted spellings of the same key collide. Reject the second occurrence with its mark before any overwrite. Library duplicate/alias flags alone do not protect event consumers.
3. **Bound untrusted work.** Proposed fixed engineering limits for 001 are 1 MiB of file bytes including any BOM, 1,048,576 decoded code points, 64 container levels, 20,000 nodes including keys, 64 Ki code points per scalar and zero aliases. Check bytes on the stream even if the earlier size check passed. Enforce counts before descending/allocating, bound numeric conversion, retain only line/column and index paths, discard source text after validation. Return a specific safe limit reason. Pin and publish the limits in both guides. Test the boundaries and excesses. The small approved document fits with substantial headroom.
4. **Validate structure.** Construct a Jackson JSON tree during bounded traversal with a pointer-to-source-mark index. Compile the trusted classpath resource `schema/0.1/test-definition.schema.json` once. Use Draft 2020-12, local `$defs`, mandatory properties, primitive types and array limits, `additionalProperties: false` everywhere, and `minProperties=maxProperties=1` with four allowlisted keys on an instruction. Assertions and version use string constants. Require nonempty strings for identities/locators in schema, then apply the same nonblank meaning in semantic checks. Configure a registry containing only this resource and built-in dialect metadata, with fallback file/classpath/HTTP resolution disabled. An input version, `$schema`, `$ref` or URI can never select a resource. Use bounded/fail-fast validation and a fixed shallow schema. Size the validator's step/depth budgets by testing the largest admitted shape so evaluation limits admit valid inputs within the published budgets. Report the first actionable violation deterministically, using its instance path and nearest enclosing mark for absent fields.
5. **Map to typed candidates.** Only a structurally conforming tree enters this internal adapter stage. Explicitly copy approved fields to simple typed candidates or local typed operands and retain source pointers. Keep exact strings here. No coercion, bean setters, partial execution or second parse of the input. Schema failure cannot create a candidate with silently defaulted operands.
6. **Check meaning.** Reject blank IDs/names/locators using a documented Unicode whitespace predicate, duplicate sibling IDs using per-parent sets, invalid version/operation or incompatible assertion pair at the construction boundary, and invalid URLs. Validate URL syntax as a hierarchical absolute HTTP or HTTPS URI with a valid nonempty server authority/host. Preserve original spelling for navigation and equality, including escape case, trailing slash, port, query and fragment. Use a URI parser, not a permissive regex or draft-dependent `format` annotation. Do not fetch URLs during validation. Literal text stays data, including text resembling a variable. Executable instruction keys and object-shaped references fail the closed schema.
7. **Publish atomically.** Construct and return one immutable validated definition only after every step and instruction succeeds. Discard the transient tree, marks and candidates after loading. Core constructors/factories defend the same invariants for programmatic construction. A failure at any location, including the last instruction, returns invalid input to the caller with zero factory calls. A missing/broken bundled schema or an internal mapper defect on a valid shape is a runner defect (technical error).

Mapping after structure eliminates most error-prone downcasts. Mapping before cross-field validation gives semantic checks typed operands and accurate identity scope. Constructing immutable domain records earlier would either admit invalid state or discard the authoring location. Source marks and sanitized errors are adapter responsibilities.

## Safe authoring diagnostics

Use controlled categories such as missing field, wrong type, unknown property, duplicate key, unsupported operation, blank identity and invalid URL. Show the selected file in safe form, known grammar path and numeric indices, 1-based source line/column and available enclosing entity context. For an unknown user key report “unexpected field” at its mark. Never insert the key, offending scalar, source snippet, parser mark buffer, validator message or validation arguments into terminal output. Protect output across both streams as specified in the [CLI contract](cli.md).
