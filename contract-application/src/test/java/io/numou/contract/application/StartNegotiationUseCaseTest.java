package io.numou.contract.application;
import io.numou.contract.domain.Contract;
import io.numou.contract.domain.Negotiation;
import org.junit.jupiter.api.Test;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
class StartNegotiationUseCaseTest {
 @Test void startsForRegisteredPartiesAndExistingRevision(){
  var c=Contract.create("tenant-a","CTR-1","GENERAL");
  c.registerParty(new Contract.Party("party-a",Contract.PartyRole.FIRST_PARTY,Optional.empty(),false));
  c.registerParty(new Contract.Party("party-b",Contract.PartyRole.SECOND_PARTY,Optional.empty(),false));
  c.addRevision(Map.of("scope","initial"),List.of(),"hash-1","actor-a",Instant.parse("2026-12-29T00:00:00Z"));
  var store=new NegotiationStore();var published=new ArrayList<Object>();
  var useCase=new StartNegotiationUseCase(new ContractStore(c),store,published::add,Clock.fixed(Instant.parse("2026-12-29T01:00:00Z"),ZoneOffset.UTC));
  UUID id=useCase.execute(new StartNegotiationUseCase.Command("tenant-a",c.id(),1,"party-a","party-b","Please review"));
  assertTrue(store.findById("tenant-a",id).isPresent());assertEquals(1,published.size());
 }
 @Test void rejectsUnregisteredParticipant(){
  var c=Contract.create("tenant-a","CTR-1","GENERAL");
  c.registerParty(new Contract.Party("party-a",Contract.PartyRole.FIRST_PARTY,Optional.empty(),false));
  c.registerParty(new Contract.Party("party-b",Contract.PartyRole.SECOND_PARTY,Optional.empty(),false));
  c.addRevision(Map.of(),List.of(),"hash","actor",Instant.now());
  var useCase=new StartNegotiationUseCase(new ContractStore(c),new NegotiationStore(),event->{},Clock.systemUTC());
  assertThrows(IllegalArgumentException.class,()->useCase.execute(new StartNegotiationUseCase.Command("tenant-a",c.id(),1,"outsider","party-b","")));
 }
 static final class ContractStore implements ContractRepository {
  private final Contract contract;ContractStore(Contract c){contract=c;}
  public Optional<Contract> findById(String tenant,UUID id){return contract.id().equals(id)&&contract.tenantId().equals(tenant)?Optional.of(contract):Optional.empty();}
  public boolean existsByReference(String tenant,String ref){return contract.tenantId().equals(tenant)&&contract.reference().equals(ref);}
  public void save(Contract ignored){}
 }
 static final class NegotiationStore implements NegotiationRepository {
  private final Map<UUID,Negotiation> data=new HashMap<>();
  public Optional<Negotiation> findById(String tenant,UUID id){return Optional.ofNullable(data.get(id)).filter(n->n.tenantId().equals(tenant));}
  public void save(Negotiation n){data.put(n.id(),n);}
 }
}
