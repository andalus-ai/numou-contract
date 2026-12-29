# Module dependencies

```text
contract-api -> contract-application -> contract-domain
```

Domain has no framework, transport, database, or messaging dependency. Application defines outbound ports. API maps external contracts to application use cases. Persistence, messaging, document, and signature adapters will be separate inward-dependent modules when their implementations and integration contracts are selected. The initial reactor deliberately stays small.
