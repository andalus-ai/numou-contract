package io.numou.contract.application;
import io.numou.contract.domain.Contract;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;
public final class CreateContractUseCase {
 public record Command(String tenantId,String reference,String type,String actorReference,String idempotencyKey) { public Command { if(tenantId==null||tenantId.isBlank()||reference==null||reference.isBlank()||type==null||type.isBlank()||actorReference==null||actorReference.isBlank()||idempotencyKey==null||idempotencyKey.isBlank()) throw new IllegalArgumentException("Tenant, reference, type, actor, and idempotency key are required"); } }
 public record ContractCreated(UUID contractId,String tenantId,String actorReference,Instant occurredAt) {}
 private final ContractRepository repository; private final DomainEventPublisher events;
 public CreateContractUseCase(ContractRepository repository,DomainEventPublisher events){this.repository=Objects.requireNonNull(repository);this.events=Objects.requireNonNull(events);}
 public UUID execute(Command command){if(repository.existsByReference(command.tenantId(),command.reference()))throw new IllegalArgumentException("Contract reference already exists");Contract c=Contract.create(command.tenantId(),command.reference(),command.type());repository.save(c);events.publish(new ContractCreated(c.id(),c.tenantId(),command.actorReference(),Instant.now()));return c.id();}
}
