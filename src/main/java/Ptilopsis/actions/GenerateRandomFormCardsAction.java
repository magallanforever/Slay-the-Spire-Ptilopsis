package Ptilopsis.actions;

import Ptilopsis.cards.RandomFormCardMod;
import basemod.helpers.CardModifierManager;
import com.megacrit.cardcrawl.actions.AbstractGameAction;
import com.megacrit.cardcrawl.actions.common.MakeTempCardInDrawPileAction;
import com.megacrit.cardcrawl.cards.AbstractCard;
import com.megacrit.cardcrawl.cards.AbstractCard.CardType;
import com.megacrit.cardcrawl.characters.AbstractPlayer;
import com.megacrit.cardcrawl.dungeons.AbstractDungeon;
import java.util.List;

public final class GenerateRandomFormCardsAction extends AbstractGameAction {
    private static final CardType[] TYPES = {CardType.ATTACK, CardType.SKILL, CardType.POWER};

    public GenerateRandomFormCardsAction(AbstractPlayer player, int cardsPerType) {
        this.source = player;
        this.amount = cardsPerType;
        this.actionType = ActionType.CARD_MANIPULATION;
    }

    @Override
    public void update() {
        if (this.isDone) { return; }
        this.isDone = true;
        if (this.source.isDeadOrEscaped()) { return; }

        for (CardType type : TYPES) {
            List<AbstractCard> candidates = CombatCardPool.collect(card ->
                    card.type == type && !card.hasTag(AbstractCard.CardTags.HEALING));
            if (candidates.isEmpty()) { continue; }
            for (int i = 0; i < this.amount; i++) {
                AbstractCard card = candidates.get(AbstractDungeon.cardRandomRng.random(candidates.size() - 1)).makeCopy();
                CardModifierManager.addModifier(card, new RandomFormCardMod(!card.exhaust));
                addToTop(new MakeTempCardInDrawPileAction(card, 1, true, true));
            }
        }
    }
}
