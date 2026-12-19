package Ptilopsis.cards;

import Ptilopsis.Ptilopsis;
import com.megacrit.cardcrawl.cards.AbstractCard;
import com.megacrit.cardcrawl.characters.AbstractPlayer;
import com.megacrit.cardcrawl.core.CardCrawlGame;
import com.megacrit.cardcrawl.dungeons.AbstractDungeon;
import com.megacrit.cardcrawl.monsters.AbstractMonster;
import com.megacrit.cardcrawl.screens.select.GridCardSelectScreen;

public class QuickSelect extends AbstractPtilopsisCard {
    public static final String ID = Ptilopsis.makeID(QuickSelect.class.getSimpleName());

    public QuickSelect() {
        super(ID, 1, CardType.SKILL, CardRarity.UNCOMMON, CardTarget.SELF);
        this.tags.add(PtilopsisCardTags.ALGORITHM);
        this.block = this.baseBlock = 3;
        this.exhaust = true;
    }

    @Override
    public void use(AbstractPlayer player, AbstractMonster monster) {
        gainBlock(player);
        addToBot(new SelectTopCard(player));
    }

    @Override
    public void upgrade() {
        if (!this.upgraded) {
            upgradeName();
            upgradeBaseCost(0);
            upgradeBlock(1);
        }
    }

    private static final class SelectTopCard extends DrawPileAction {
        private GridCardSelectScreen selection;

        SelectTopCard(AbstractPlayer player) {
            super(player);
        }

        @Override
        protected void updatePile() {
            if (AbstractDungeon.isScreenUp) { return; }
            if (this.selection == null) {
                if (this.drawPile.size() < 2) {
                    this.isDone = true;
                    return;
                }
                this.selection = AbstractDungeon.gridSelectScreen;
                String prompt = CardCrawlGame.languagePack.getCardStrings(ID).EXTENDED_DESCRIPTION[0];
                this.selection.open(this.drawPile, 1, prompt, false, false, false, false);
                return;
            }

            this.isDone = true;
            if (this.selection != AbstractDungeon.gridSelectScreen || this.selection.targetGroup != this.drawPile
                    || this.selection.selectedCards.isEmpty()) { return; }
            AbstractCard selected = this.selection.selectedCards.get(0);
            this.selection.selectedCards.clear();
            if (!this.drawPile.contains(selected)) { return; }
            selected.unhover();
            this.drawPile.removeCard(selected);
            this.drawPile.addToTop(selected);
            this.drawPile.applyPowers();
        }

        @Override
        protected void onCancel() {
            if (this.selection == null || this.selection.targetGroup != this.drawPile) { return; }
            this.selection.selectedCards.clear();
            if (isCurrentPile() && this.selection == AbstractDungeon.gridSelectScreen
                    && AbstractDungeon.isScreenUp && AbstractDungeon.screen == AbstractDungeon.CurrentScreen.GRID) {
                AbstractDungeon.closeCurrentScreen();
            }
        }
    }
}
