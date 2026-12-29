package io.numou.contract.domain;
import org.junit.jupiter.api.Test;
import java.time.Instant;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;
class ContractTest {
 @Test void createsTenantScopedDraft(){var c=Contract.create("tenant-a","CTR-1","GENERAL");assertEquals(Contract.Status.DRAFT,c.status());assertEquals("tenant-a",c.tenantId());}
 @Test void rolesAreContractSpecific(){var a=Contract.create("t","A","GENERAL");var b=Contract.create("t","B","GENERAL");a.registerParty(new Contract.Party("person-1",Contract.PartyRole.FIRST_PARTY,java.util.Optional.empty(),false));b.registerParty(new Contract.Party("person-1",Contract.PartyRole.GUARANTOR,java.util.Optional.empty(),false));assertEquals(1,a.parties().size());assertEquals(1,b.parties().size());}
 @Test void rejectsDuplicatePartyRole(){var c=Contract.create("t","A","GENERAL");var p=new Contract.Party("p1",Contract.PartyRole.FIRST_PARTY,java.util.Optional.empty(),false);c.registerParty(p);assertThrows(IllegalArgumentException.class,()->c.registerParty(p));}
 @Test void revisionsAreSequentialSnapshots(){var c=Contract.create("t","A","GENERAL");var one=c.addRevision(Map.of("amount","100"),null,"hash-1","actor",Instant.now());var two=c.addRevision(Map.of("amount","200"),null,"hash-2","actor",Instant.now());assertEquals(1,one.number());assertEquals(2,two.number());assertEquals("100",one.terms().get("amount"));assertThrows(UnsupportedOperationException.class,()->one.terms().put("x","y"));}
 @Test void reviewRequiresPartiesAndRevision(){var c=Contract.create("t","A","GENERAL");assertThrows(IllegalStateException.class,()->c.transitionTo(Contract.Status.IN_REVIEW));c.registerParty(new Contract.Party("p1",Contract.PartyRole.FIRST_PARTY,java.util.Optional.empty(),false));c.registerParty(new Contract.Party("p2",Contract.PartyRole.SECOND_PARTY,java.util.Optional.empty(),false));c.addRevision(Map.of(),null,"hash","actor",Instant.now());c.transitionTo(Contract.Status.IN_REVIEW);assertEquals(Contract.Status.IN_REVIEW,c.status());}
}
