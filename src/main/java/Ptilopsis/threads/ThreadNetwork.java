package Ptilopsis.threads;

import com.megacrit.cardcrawl.characters.AbstractPlayer;
import com.megacrit.cardcrawl.orbs.AbstractOrb;
import com.megacrit.cardcrawl.orbs.EmptyOrbSlot;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Supplier;

public final class ThreadNetwork {
    private final AbstractPlayer owner;

    private ThreadNetwork(AbstractPlayer player) {
        this.owner = player;
    }

    public static ThreadNetwork forPlayer(AbstractPlayer player) {
        return new ThreadNetwork(player);
    }

    public static int activeThreadCount(AbstractPlayer player) {
        int count = 0;
        for (AbstractOrb orb : player.orbs) {
            if (orb instanceof ThreadOrb && !((ThreadOrb) orb).isEmpty()) {
                count++;
            }
        }
        return count;
    }

    public static int threadCount(AbstractPlayer player) {
        int count = 0;
        for (AbstractOrb orb : player.orbs) {
            if (orb instanceof ThreadOrb) {
                count++;
            }
        }
        return count;
    }

    public static int fixedThreadCount(AbstractPlayer player) {
        if (player == null) {
            return 0;
        }
        int count = 0;
        for (AbstractOrb orb : player.orbs) {
            if (orb instanceof ThreadOrb && !((ThreadOrb) orb).isMutable()) {
                count++;
            }
        }
        return count;
    }

    public void createEmptyMutableSlot() {
        getOwner().channelOrb(new ThreadOrb(true));
    }

    public void loseSlotAndCreateMutableThread() {
        AbstractPlayer player = getOwner();
        AbstractOrb removed = player.orbs.isEmpty() ? null : player.orbs.get(player.orbs.size() - 1);
        player.decreaseMaxOrbSlots(1);
        // Native slot loss removes the last slot without invoking its lifecycle.
        if (removed instanceof ThreadOrb && !player.orbs.contains(removed)) {
            ((ThreadOrb) removed).destroy(player);
        }
        if (player.maxOrbs > 0) {
            createEmptyMutableSlot();
        }
        refreshCards();
    }

    public void onCardPlayed(com.megacrit.cardcrawl.cards.AbstractCard card, int count) {
        for (ThreadOrb orb : threadOrbs()) {
            orb.onCardPlayed(getOwner(), card, count);
        }
    }

    public void installReadOnly(ThreadFunction function) {
        getOwner().channelOrb(new ThreadOrb(false, function));
    }

    public void fillEmptyReadOnlySlots(Supplier<ThreadFunction> createFunction) {
        int emptySlots = 0;
        for (AbstractOrb orb : getOwner().orbs) {
            if (orb instanceof EmptyOrbSlot) {
                emptySlots++;
            }
        }
        for (int i = 0; i < emptySlots; i++) {
            installReadOnly(createFunction.get());
        }
    }

    public void mountMutable(ThreadFunction function) {
        ThreadOrb orb = findEmptyMutableOrb();
        if (orb == null) {
            orb = findOccupiedMutableOrb();
        }
        if (orb == null) {
            installNewMutable(function);
            return;
        }

        orb.mount(function, getOwner());
    }

    public void installNewMutable(ThreadFunction function) {
        getOwner().channelOrb(new ThreadOrb(true, function));
    }

    public void triggerAllEndOfTurnEffects() {
        List<ThreadOrb> orbs = threadOrbs();
        if (orbs.isEmpty()) {
            return;
        }
        for (ThreadOrb orb : orbs) {
            orb.triggerEndOfTurnEffect(getOwner());
        }
    }

    public void triggerAllDestructEffects() {
        List<ThreadOrb> orbs = threadOrbs();
        if (orbs.isEmpty()) {
            return;
        }
        for (ThreadOrb orb : orbs) {
            orb.triggerDestructEffect(getOwner());
        }
    }

    // AbstractOrb.setSlot lays out the native queue from right to left.
    private ThreadOrb leftmostThread() {
        for (int i = owner.orbs.size() - 1; i >= 0; i--) {
            AbstractOrb orb = owner.orbs.get(i);
            if (orb instanceof ThreadOrb) {
                return (ThreadOrb) orb;
            }
        }
        return null;
    }

    public void triggerLeftmostDestructEffect() {
        ThreadOrb left = leftmostThread();
        if (left != null) {
            left.triggerDestructEffect(getOwner());
        }
    }

    public void duplicateLeftmost() {
        AbstractPlayer player = getOwner();
        ThreadOrb left = leftmostThread();
        if (left == null || player.maxOrbs <= 0) {
            return;
        }

        ThreadOrb copy = left.duplicate();
        // Native overflow evokes the oldest orb. This command specifically replaces the leftmost thread.
        if (player.orbs.stream().noneMatch(orb -> orb instanceof EmptyOrbSlot)) {
            destructAndRefresh(left);
        }
        player.channelOrb(copy);
    }

    public void rotateLeftToRight() {
        List<ThreadOrb> threads = threadOrbs();
        if (threads.size() < 2) {
            return;
        }

        Collections.rotate(threads, 1);
        List<AbstractOrb> slots = getOwner().orbs;
        int threadIndex = 0;
        for (int slot = 0; slot < slots.size(); slot++) {
            if (slots.get(slot) instanceof ThreadOrb) {
                slots.set(slot, threads.get(threadIndex++));
            }
        }
        relayoutOrbs();
    }

    public void triggerEdgeDestructEffects() {
        List<ThreadOrb> orbs = threadOrbs();
        if (orbs.isEmpty()) {
            return;
        }

        ThreadOrb left = orbs.get(orbs.size() - 1);
        ThreadOrb right = orbs.get(0);
        left.triggerDestructEffect(getOwner());
        right.triggerDestructEffect(getOwner());
    }

    public int destructAllThreads() {
        List<ThreadOrb> orbs = threadOrbs();
        int count = 0;
        for (ThreadOrb orb : orbs) {
            if (removeThreadOrb(orb)) {
                count++;
            }
        }
        relayoutOrbs();
        refreshCards();
        return count;
    }

    public void destructThread(ThreadOrb orb) {
        destructAndRefresh(orb);
    }

    public boolean destructLeftmost() {
        ThreadOrb left = leftmostThread();
        return left != null && destructAndRefresh(left);
    }

    private boolean destructAndRefresh(ThreadOrb orb) {
        if (!removeThreadOrb(orb)) {
            return false;
        }
        relayoutOrbs();
        refreshCards();
        return true;
    }

    private boolean removeThreadOrb(ThreadOrb orb) {
        AbstractPlayer player = getOwner();
        int index = player.orbs.indexOf(orb);
        if (index < 0) {
            return false;
        }
        // Orb updates iterate this list, so shift slots without changing its size.
        for (int i = index; i < player.orbs.size() - 1; i++) {
            player.orbs.set(i, player.orbs.get(i + 1));
        }
        player.orbs.set(player.orbs.size() - 1, new EmptyOrbSlot());
        // The slot must already be absent if a destruction callback changes the network.
        orb.destroy(player);
        return true;
    }

    private ThreadOrb findEmptyMutableOrb() {
        for (ThreadOrb orb : threadOrbs()) {
            if (orb.isMutable() && orb.isEmpty()) {
                return orb;
            }
        }
        return null;
    }

    private ThreadOrb findOccupiedMutableOrb() {
        for (ThreadOrb orb : threadOrbs()) {
            if (orb.isMutable() && !orb.isEmpty()) {
                return orb;
            }
        }
        return null;
    }

    private List<ThreadOrb> threadOrbs() {
        ArrayList<ThreadOrb> result = new ArrayList<>();
        for (AbstractOrb orb : getOwner().orbs) {
            if (orb instanceof ThreadOrb) {
                result.add((ThreadOrb) orb);
            }
        }
        return result;
    }

    private void relayoutOrbs() {
        AbstractPlayer player = getOwner();
        for (int i = 0; i < player.orbs.size(); i++) {
            player.orbs.get(i).setSlot(i, player.maxOrbs);
        }
    }

    private AbstractPlayer getOwner() {
        return this.owner;
    }

    private void refreshCards() {
        this.owner.hand.applyPowers();
    }
}
