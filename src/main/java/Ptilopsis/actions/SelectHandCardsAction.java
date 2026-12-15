package Ptilopsis.actions;

import com.megacrit.cardcrawl.actions.AbstractGameAction;
import com.megacrit.cardcrawl.cards.AbstractCard;
import com.megacrit.cardcrawl.characters.AbstractPlayer;
import com.megacrit.cardcrawl.dungeons.AbstractDungeon;
import com.megacrit.cardcrawl.rooms.AbstractRoom;
import com.megacrit.cardcrawl.screens.select.HandCardSelectScreen;
import java.util.ArrayList;
import java.util.List;

/** Owns a hand selection until its result is collected or the combat ends. */
public abstract class SelectHandCardsAction extends AbstractGameAction {
    protected final AbstractPlayer player;
    private final AbstractRoom room;
    private HandCardSelectScreen selection;

    protected SelectHandCardsAction(AbstractPlayer player) {
        this.player = player;
        this.room = AbstractDungeon.currMapNode == null ? null : AbstractDungeon.getCurrRoom();
        this.target = this.source = player;
        this.actionType = ActionType.CARD_MANIPULATION;
    }

    @Override
    public final void update() {
        if (this.isDone) { return; }
        if (!isSameRoom() || this.player.isDeadOrEscaped() || this.room.phase != AbstractRoom.RoomPhase.COMBAT
                || this.room.monsters.areMonstersBasicallyDead()) {
            this.isDone = true;
            cancelSelection();
            return;
        }
        if (AbstractDungeon.isScreenUp) { return; }

        if (this.selection == null) {
            int count = Math.min(selectionLimit(), this.player.hand.size());
            if (count <= 0) {
                this.isDone = true;
                return;
            }
            this.selection = AbstractDungeon.handCardSelectScreen;
            boolean optional = isSelectionOptional();
            this.selection.open(selectionPrompt(), count, false, optional, false, false, optional);
            onSelectionOpened();
            return;
        }

        this.isDone = true;
        if (!hasPendingSelection()) { return; }
        List<AbstractCard> selected = new ArrayList<>(this.selection.selectedCards.group);
        clearSelection();
        onCardsSelected(selected);
        this.player.hand.refreshHandLayout();
        this.player.hand.applyPowers();
    }

    protected abstract int selectionLimit();
    protected boolean isSelectionOptional() { return true; }
    protected abstract String selectionPrompt();
    protected abstract void onCardsSelected(List<AbstractCard> selected);
    protected void onSelectionOpened() { }

    private boolean isSameRoom() {
        return this.player != null && this.player == AbstractDungeon.player && this.room != null
                && AbstractDungeon.currMapNode != null && AbstractDungeon.getCurrRoom() == this.room;
    }

    private boolean hasPendingSelection() {
        return this.selection != null && this.selection == AbstractDungeon.handCardSelectScreen
                && !this.selection.wereCardsRetrieved;
    }

    private void clearSelection() {
        this.selection.selectedCards.clear();
        this.selection.wereCardsRetrieved = true;
    }

    private void cancelSelection() {
        if (!isSameRoom() || !hasPendingSelection()) { return; }
        clearSelection();
        if (AbstractDungeon.isScreenUp && AbstractDungeon.screen == AbstractDungeon.CurrentScreen.HAND_SELECT) {
            AbstractDungeon.closeCurrentScreen();
        }
    }
}
