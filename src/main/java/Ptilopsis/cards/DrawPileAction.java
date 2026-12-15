package Ptilopsis.cards;

import com.megacrit.cardcrawl.actions.AbstractGameAction;
import com.megacrit.cardcrawl.cards.CardGroup;
import com.megacrit.cardcrawl.characters.AbstractPlayer;
import com.megacrit.cardcrawl.dungeons.AbstractDungeon;
import com.megacrit.cardcrawl.rooms.AbstractRoom;

/** A queued pile change belongs to the combat and pile in which it was played. */
abstract class DrawPileAction extends AbstractGameAction {
    private final AbstractRoom room;
    protected final AbstractPlayer player;
    protected final CardGroup drawPile;

    DrawPileAction(AbstractPlayer player) {
        this.player = player;
        this.drawPile = player.drawPile;
        this.room = AbstractDungeon.currMapNode == null ? null : AbstractDungeon.getCurrRoom();
        this.actionType = ActionType.CARD_MANIPULATION;
    }

    @Override
    public final void update() {
        if (this.isDone) { return; }
        if (!isCurrentPile() || this.player.isDead || this.player.isDeadOrEscaped()
                || this.room.phase != AbstractRoom.RoomPhase.COMBAT || this.room.isBattleOver
                || this.room.monsters.areMonstersBasicallyDead()) {
            this.isDone = true;
            onCancel();
            return;
        }
        updatePile();
    }

    protected final boolean isCurrentPile() {
        return this.player == AbstractDungeon.player && this.player.drawPile == this.drawPile
                && this.room != null && AbstractDungeon.currMapNode != null && AbstractDungeon.getCurrRoom() == this.room;
    }

    protected abstract void updatePile();
    protected void onCancel() { }
}
