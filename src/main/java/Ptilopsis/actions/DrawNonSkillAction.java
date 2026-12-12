package Ptilopsis.actions;

import com.megacrit.cardcrawl.actions.AbstractGameAction;
import com.megacrit.cardcrawl.cards.AbstractCard;
import com.megacrit.cardcrawl.characters.AbstractPlayer;
import com.megacrit.cardcrawl.dungeons.AbstractDungeon;
import java.util.ArrayList;
import java.util.List;

/** Targeted retrieval, matching DrawPileToHandAction's no-match and full-hand rules. */
public class DrawNonSkillAction extends AbstractGameAction {
    private final AbstractPlayer player;

    public DrawNonSkillAction(AbstractPlayer player, int amount) {
        this.player = player;
        this.amount = amount;
        this.actionType = ActionType.CARD_MANIPULATION;
    }

    @Override
    public void update() {
        if (this.isDone) { return; }
        this.isDone = true;
        if (this.player.isDeadOrEscaped()) { return; }
        List<AbstractCard> candidates = new ArrayList<>();
        for (AbstractCard card : this.player.drawPile.group) {
            if (card.type != AbstractCard.CardType.SKILL) { candidates.add(card); }
        }
        for (int i = 0; i < this.amount && !candidates.isEmpty(); i++) {
            AbstractCard card = candidates.remove(AbstractDungeon.shuffleRng.random(candidates.size() - 1));
            if (this.player.hand.size() >= 10) {
                this.player.drawPile.moveToDiscardPile(card);
                this.player.createHandIsFullDialog();
            } else {
                this.player.drawPile.moveToHand(card, this.player.drawPile);
            }
        }
    }
}
