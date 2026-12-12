package Ptilopsis.actions;

import Ptilopsis.powers.StaticPulsePower;
import com.megacrit.cardcrawl.actions.AbstractGameAction;
import com.megacrit.cardcrawl.cards.AbstractCard;
import com.megacrit.cardcrawl.cards.CardGroup;
import com.megacrit.cardcrawl.characters.AbstractPlayer;
import java.util.ArrayList;

/** Resolves against the piles when the action runs, including during thread playback. */
public class StaticPulseAction extends AbstractGameAction {
    private final AbstractPlayer player;

    public StaticPulseAction(AbstractPlayer player) {
        this.player = player;
        this.actionType = ActionType.CARD_MANIPULATION;
    }

    @Override
    public void update() {
        if (this.isDone) { return; }
        this.isDone = true;
        if (this.player.isDeadOrEscaped()) { return; }
        boolean moved = moveNonSkills(this.player.discardPile);
        moved |= moveNonSkills(this.player.hand);
        if (moved) { this.player.drawPile.shuffle(); }
        StaticPulsePower power = (StaticPulsePower) this.player.getPower(StaticPulsePower.POWER_ID);
        if (power != null) {
            for (AbstractCard card : this.player.hand.group) {
                power.discountSkill(card);
            }
        }
        this.player.hand.refreshHandLayout();
        this.player.onCardDrawOrDiscard();
    }

    private boolean moveNonSkills(CardGroup source) {
        boolean moved = false;
        for (AbstractCard card : new ArrayList<>(source.group)) {
            if (card.type != AbstractCard.CardType.SKILL) {
                source.moveToDeck(card, false);
                moved = true;
            }
        }
        return moved;
    }
}
