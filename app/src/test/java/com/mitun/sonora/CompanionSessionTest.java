package com.mitun.sonora;
import org.junit.Test;
import static org.junit.Assert.*;

public class CompanionSessionTest {
    @Test public void oldResultCannotPublishAfterStopOrReplacement() {
        CompanionSession session=new CompanionSession(); Object first=new Object(),second=new Object();
        session.enable(first); long token=session.generation();
        assertTrue(session.accepts(first,token));
        session.enable(second); assertFalse(session.accepts(first,token));
        long replacement=session.generation(); session.stop(second,false);
        assertFalse(session.accepts(second,replacement)); session.visible(first); assertNull(session.owner());
    }
    @Test public void previousActivityStoppingDoesNotStopTheNewVisibleOwner() {
        CompanionSession session=new CompanionSession(); Object home=new Object(),tools=new Object();
        session.enable(home); session.visible(tools); session.stop(home,false); assertSame(tools,session.owner());
        session.stop(tools,false); assertNull(session.owner());
    }
    @Test public void configurationRecreationPreservesOptInButInvalidatesOldDelivery() {
        CompanionSession session=new CompanionSession(); Object first=new Object(),next=new Object();
        session.enable(first); long token=session.generation(); session.stop(first,true);
        assertNull(session.owner()); session.visible(next); assertSame(next,session.owner());
        assertFalse(session.accepts(first,token)); session.disable(); assertNull(session.owner());
    }
}
