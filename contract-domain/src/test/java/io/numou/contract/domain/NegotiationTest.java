package io.numou.contract.domain;
import org.junit.jupiter.api.Test;
import java.time.Instant;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;
class NegotiationTest {
 private static final Instant NOW=Instant.parse("2026-12-29T00:00:00Z");
 private Negotiation negotiation(){return Negotiation.start(UUID.randomUUID(),"tenant-a",UUID.randomUUID(),1,"party-a","party-b","Initial proposal",NOW);}
 @Test void addressedPartyCanAccept(){var n=negotiation();n.accept("party-b","Agreed",NOW.plusSeconds(1));assertEquals(Negotiation.Status.ACCEPTED,n.status());assertEquals(Negotiation.RoundStatus.ACCEPTED,n.rounds().getFirst().status());assertEquals("party-b",n.rounds().getFirst().responseBy());}
 @Test void onlyRecipientCanRespond(){var n=negotiation();assertThrows(IllegalStateException.class,()->n.accept("party-a","",NOW));assertEquals(Negotiation.Status.OPEN,n.status());}
 @Test void counterproposalPreservesHistory(){var n=negotiation();n.counterPropose("party-b",2,"Revised terms",NOW.plusSeconds(1));assertEquals(2,n.rounds().size());assertEquals(Negotiation.RoundStatus.COUNTERED,n.rounds().get(0).status());assertEquals("party-b",n.rounds().get(1).proposerPartyReference());assertEquals("party-a",n.rounds().get(1).recipientPartyReference());assertEquals(2,n.rounds().get(1).revisionNumber());}
 @Test void counterproposalRequiresNewerRevision(){var n=negotiation();assertThrows(IllegalArgumentException.class,()->n.counterPropose("party-b",1,"No change",NOW));assertEquals(1,n.rounds().size());}
 @Test void rejectionRequiresReasonAndClosesNegotiation(){var n=negotiation();assertThrows(IllegalArgumentException.class,()->n.reject("party-b"," ",NOW));n.reject("party-b","Terms unacceptable",NOW);assertEquals(Negotiation.Status.REJECTED,n.status());assertThrows(IllegalStateException.class,()->n.accept("party-b","",NOW));}
 @Test void onlyProposerCanWithdraw(){var n=negotiation();assertThrows(IllegalStateException.class,()->n.withdraw("party-b","withdraw",NOW));n.withdraw("party-a","Withdrawn",NOW);assertEquals(Negotiation.Status.WITHDRAWN,n.status());}
 @Test void historyIsReadOnly(){var n=negotiation();assertThrows(UnsupportedOperationException.class,()->n.rounds().clear());}
}
