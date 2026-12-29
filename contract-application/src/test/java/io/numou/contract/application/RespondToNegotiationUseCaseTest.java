package io.numou.contract.application;
import io.numou.contract.domain.Contract;
import io.numou.contract.domain.Negotiation;
import org.junit.jupiter.api.Test;
import java.time.Clock;
import java.time.Instant;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
class RespondToNegotiationUseCaseTest {
 @Test void counterproposalMustReferenceRevisionOnSameContract(){
  var c=Contract.create("tenant-a","CTR-1","GENERAL");
  c.registerParty(new Contract.Party("a",Contract.PartyRole.FIRST_PARTY,Optional.empty(),false));
  c.registerParty(new Contract.Party("b",Contract.PartyRole.SECOND_PARTY,Optional.empty(),false));
  c.addRevision(Map.of(),List.of(),"hash-1","actor",Instant.now());
  var n=Negotiation.start(UUID.randomUUID(),"tenant-a",c.id(),1,"a","b","offer",Instant.now());
  var store=new NegotiationStore(n);
  var useCase=new RespondToNegotiationUseCase(new ContractStore(c),store,event->{},Clock.systemUTC());
  assertThrows(IllegalArgumentException.class,()->useCase.execute(new RespondToNegotiationUseCase.Command("tenant-a",n.id(),"b",RespondToNegotiationUseCase.Action.COUNTER_PROPOSE,2,"counter")));
  assertEquals(1,n.rounds().size());
 }
 @Test void tenantScopedLookupDoesNotLeakNegotiation(){
  var n=Negotiation.start(UUID.randomUUID(),"tenant-a",UUID.randomUUID(),1,"a","b","offer",Instant.now());
  var useCase=new RespondToNegotiationUseCase(new ContractStore(null),new NegotiationStore(n),event->{},Clock.systemUTC());
  assertThrows(IllegalArgumentException.class,()->useCase.execute(new RespondToNegotiationUseCase.Command("tenant-b",n.id(),"b",RespondToNegotiationUseCase.Action.ACCEPT,null,"yes")));
 }
 static final class ContractStore implements ContractRepository {
  private final Contract c;ContractStore(Contract c){this.c=c;}
  public Optional<Contract> findById(String tenant,UUID id){return c!=null&&c.tenantId().equals(tenant)&&c.id().equals(id)?Optional.of(c):Optional.empty();}
  public boolean existsByReference(String tenant,String ref){return c!=null&&c.tenantId().equals(tenant)&&c.reference().equals(ref);}
  public void save(Contract ignored){}
 }
 static final class NegotiationStore implements NegotiationRepository {
  private final Negotiation n;NegotiationStore(Negotiation n){this.n=n;}
  public Optional<Negotiation> findById(String tenant,UUID id){return n.tenantId().equals(tenant)&&n.id().equals(id)?Optional.of(n):Optional.empty();}
  public void save(Negotiation ignored){}
 }
}
