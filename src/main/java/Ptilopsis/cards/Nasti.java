package Ptilopsis.cards;

import Ptilopsis.Ptilopsis;
import com.megacrit.cardcrawl.actions.AbstractGameAction;
import com.megacrit.cardcrawl.actions.common.MakeTempCardInHandAction;
import com.megacrit.cardcrawl.cards.AbstractCard;
import com.megacrit.cardcrawl.characters.AbstractPlayer;
import com.megacrit.cardcrawl.dungeons.AbstractDungeon;
import com.megacrit.cardcrawl.monsters.AbstractMonster;
import java.util.List;

public class Nasti extends AbstractPtilopsisCard {
    public static final String ID = Ptilopsis.makeID(Nasti.class.getSimpleName());

    public Nasti() {
        super(ID, 1, CardType.SKILL, CardRarity.RARE, CardTarget.SELF);
        this.magicNumber = this.baseMagicNumber = 1;
        this.exhaust = true;
    }

    @Override
    public void use(AbstractPlayer player, AbstractMonster monster) {
        addToBot(new CopyRecentCardsAction(this.magicNumber));
    }

    @Override
    public void upgrade() {
        if (!this.upgraded) {
            upgradeName();
            upgradeMagicNumber(1);
        }
    }

    private static final class CopyRecentCardsAction extends AbstractGameAction {
        private CopyRecentCardsAction(int count) {
            this.amount = count;
            this.actionType = ActionType.CARD_MANIPULATION;
        }

        @Override
        public void update() {
            if (this.isDone) { return; }
            this.isDone = true;
            List<AbstractCard> played = AbstractDungeon.actionManager.cardsPlayedThisTurn;
            // Prepending newest first restores the original play order in hand.
            for (int i = played.size() - 1; i >= 0 && this.amount > 0; i--) {
                AbstractCard card = played.get(i);
                if (card == null || ID.equals(card.cardID) || card.purgeOnUse
                        || card.isInAutoplay || card instanceof ThreadEffectCard) {
                    continue;
                }
                AbstractCard copy = card.makeStatEquivalentCopy();
                FreeExhaustCardMod.applyTo(copy);
                addToTop(new MakeTempCardInHandAction(copy, 1));
                this.amount--;
            }
        }
    }
}
