package io.numou.contract.application;

import io.numou.contract.domain.*;
import org.junit.jupiter.api.Test;
import java.time.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class ContractApprovalExecutionFlowTest {
    private static final Instant NOW=Instant.parse("2026-06-01T00:00:00Z");
    private static final Clock CLOCK=Clock.fixed(NOW,ZoneOffset.UTC);

    @Test void approvalSignatureAndActivationAreDistinctLifecycleStages() {
        var contracts=new Contracts();
        var workflows=new Workflows();
        var executions=new Executions();
        var published=new ArrayList<Object>();
        DomainEventPublisher events=published::add;

        Contract contract=Contract.create("tenant-a","AGR-001","SERVICE");
        contract.registerParty(new Contract.Party("party-a",Contract.PartyRole.FIRST_PARTY,Optional.empty(),true));
        contract.registerParty(new Contract.Party("party-b",Contract.PartyRole.SECOND_PARTY,Optional.empty(),true));
        contract.addRevision(Map.of("scope","services"),List.of(),"sha256:revision-1","author",NOW);
        contract.transitionTo(Contract.Status.IN_REVIEW);
        contracts.save(contract);

        var request=new RequestContractApprovalUseCase(contracts,workflows,events,CLOCK);
        UUID workflowId=request.execute(new RequestContractApprovalUseCase.Command("tenant-a",contract.id(),1,NOW,
            List.of(new ApprovalWorkflow.Assignee("legal","party-a"),new ApprovalWorkflow.Assignee("owner","party-b"))));
        assertEquals(Contract.Status.PENDING_APPROVAL,contract.status());

        var decide=new DecideContractApprovalUseCase(contracts,workflows,executions,
            (tenant,contractId,party,actor)->assertEquals(party,actor),events,CLOCK);
        decide.execute(new DecideContractApprovalUseCase.Command("tenant-a",workflowId,"legal","party-a","party-a",true,"approved"));
        assertEquals(Contract.Status.PENDING_APPROVAL,contract.status());
        decide.execute(new DecideContractApprovalUseCase.Command("tenant-a",workflowId,"owner","party-b","party-b",true,"approved"));
        assertEquals(Contract.Status.PENDING_EXECUTION,contract.status());

        var sign=new RecordContractSignatureUseCase(contracts,executions,
            (tenant,contractId,party,actor)->assertEquals(party,actor),events,CLOCK);
        sign.execute(new RecordContractSignatureUseCase.Command("tenant-a",contract.id(),"party-a","party-a","provider","evidence-a","sha256:revision-1"));
        assertEquals(Contract.Status.PENDING_EXECUTION,contract.status());
        sign.execute(new RecordContractSignatureUseCase.Command("tenant-a",contract.id(),"party-b","party-b","provider","evidence-b","sha256:revision-1"));
        assertEquals(Contract.Status.EXECUTED,contract.status());

        new ActivateContractUseCase(contracts,executions,events,CLOCK)
            .execute(new ActivateContractUseCase.Command("tenant-a",contract.id()));
        assertEquals(Contract.Status.ACTIVE,contract.status());
        assertTrue(published.stream().anyMatch(e->e instanceof ActivateContractUseCase.ContractActivated));
    }

    private static final class Contracts implements ContractRepository {
        private final Map<UUID,Contract> values=new HashMap<>();
        public Optional<Contract> findById(String tenantId,UUID id){return Optional.ofNullable(values.get(id)).filter(c->c.tenantId().equals(tenantId));}
        public boolean existsByReference(String tenantId,String reference){return values.values().stream().anyMatch(c->c.tenantId().equals(tenantId)&&c.reference().equals(reference));}
        public void save(Contract contract){values.put(contract.id(),contract);}
    }
    private static final class Workflows implements ApprovalWorkflowRepository {
        private final Map<UUID,ApprovalWorkflow> values=new HashMap<>();
        public Optional<ApprovalWorkflow> findById(String tenantId,UUID id){return Optional.ofNullable(values.get(id)).filter(w->w.tenantId().equals(tenantId));}
        public void save(ApprovalWorkflow workflow){values.put(workflow.id(),workflow);}
    }
    private static final class Executions implements ContractExecutionRepository {
        private final Map<UUID,ContractExecution> values=new HashMap<>();
        public Optional<ContractExecution> findByContractId(String tenantId,UUID id){return Optional.ofNullable(values.get(id)).filter(e->e.tenantId().equals(tenantId));}
        public void save(ContractExecution execution){values.put(execution.contractId(),execution);}
    }
}
