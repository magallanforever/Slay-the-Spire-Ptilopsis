package Ptilopsis.cards;

import Ptilopsis.Ptilopsis;
import Ptilopsis.actions.SelectHandCardsAction;
import com.megacrit.cardcrawl.actions.AbstractGameAction.AttackEffect;
import com.megacrit.cardcrawl.cards.AbstractCard;
import com.megacrit.cardcrawl.characters.AbstractPlayer;
import com.megacrit.cardcrawl.core.CardCrawlGame;
import com.megacrit.cardcrawl.monsters.AbstractMonster;
import java.util.List;

public class InsertionSort extends AbstractPtilopsisCard {
    public static final String ID = Ptilopsis.makeID(InsertionSort.class.getSimpleName());

    public InsertionSort() {
        super(ID, 1, CardType.ATTACK, CardRarity.UNCOMMON, CardTarget.ENEMY);
        this.tags.add(PtilopsisCardTags.ALGORITHM);
        this.damage = this.baseDamage = 4;
        this.block = this.baseBlock = 2;
    }

    @Override
    public void use(AbstractPlayer player, AbstractMonster monster) {
        dealDamage(player, monster, AttackEffect.SLASH_DIAGONAL);
        gainBlock(player);
        addToBot(new InsertCard(player));
    }

    @Override
    public void upgrade() {
        if (!this.upgraded) {
            upgradeName();
            upgradeDamage(1);
            upgradeBlock(1);
        }
    }

    private static final class InsertCard extends SelectHandCardsAction {
        private InsertCard(AbstractPlayer player) {
            super(player);
        }

        @Override protected int selectionLimit() { return 1; }
        @Override protected boolean isSelectionOptional() { return false; }

        @Override
        protected String selectionPrompt() {
            return CardCrawlGame.languagePack.getCardStrings(ID).EXTENDED_DESCRIPTION[0];
        }

        @Override
        protected void onCardsSelected(List<AbstractCard> selected) {
            if (selected.isEmpty()) { return; }
            AbstractCard card = selected.get(0);
            this.player.hand.removeCard(card);
            card.unhover();
            DrawPileOrder.insertAscending(this.player.drawPile.group, card, CardCostOrder::effectiveCost);
            this.player.drawPile.applyPowers();
        }
    }
}
