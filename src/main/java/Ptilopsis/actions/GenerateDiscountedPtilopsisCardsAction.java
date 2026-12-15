package Ptilopsis.actions;

import Ptilopsis.cards.FreeExhaustCardMod;
import Ptilopsis.character.PtilopsisCharacter;
import com.megacrit.cardcrawl.actions.AbstractGameAction;
import com.megacrit.cardcrawl.actions.common.MakeTempCardInHandAction;
import com.megacrit.cardcrawl.cards.AbstractCard;
import com.megacrit.cardcrawl.core.AbstractCreature;
import com.megacrit.cardcrawl.dungeons.AbstractDungeon;
import com.megacrit.cardcrawl.helpers.CardLibrary;
import java.util.ArrayList;

public class GenerateDiscountedPtilopsisCardsAction extends AbstractGameAction {
    public GenerateDiscountedPtilopsisCardsAction(AbstractCreature source, int cardCount) {
        this.source = source;
        this.amount = cardCount;
        this.actionType = ActionType.CARD_MANIPULATION;
    }

    @Override
    public void update() {
        if (this.isDone) { return; }
        this.isDone = true;
        ArrayList<AbstractCard> cards = CardLibrary.getCardList(PtilopsisCharacter.LibraryEnums.PTILOPSIS_COLOR);
        if (cards == null || cards.isEmpty()) {
            return;
        }

        for (int i = 0; i < this.amount; i++) {
            AbstractCard card = cards.get(AbstractDungeon.cardRandomRng.random(cards.size() - 1)).makeStatEquivalentCopy();
            FreeExhaustCardMod.applyTo(card);
            addToTop(new MakeTempCardInHandAction(card, true));
        }
    }
}
