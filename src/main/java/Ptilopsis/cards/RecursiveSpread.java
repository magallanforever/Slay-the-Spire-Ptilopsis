package Ptilopsis.cards;

import Ptilopsis.Ptilopsis;
import Ptilopsis.powers.MasterTheoremPower;
import com.megacrit.cardcrawl.actions.AbstractGameAction;
import com.megacrit.cardcrawl.actions.common.ApplyPowerAction;
import com.megacrit.cardcrawl.characters.AbstractPlayer;
import com.megacrit.cardcrawl.core.CardCrawlGame;
import com.megacrit.cardcrawl.monsters.AbstractMonster;
import com.megacrit.cardcrawl.powers.AbstractPower;
import java.util.List;

public class RecursiveSpread extends AbstractPtilopsisCard {
    public static final String ID = Ptilopsis.makeID(RecursiveSpread.class.getSimpleName());

    public RecursiveSpread() {
        super(ID, 1, CardType.SKILL, CardRarity.UNCOMMON, CardTarget.ENEMY);
        this.exhaust = true;
    }

    @Override
    public void use(AbstractPlayer player, AbstractMonster monster) {
        boolean copyAllStacks = this.upgraded;
        addToBot(new AbstractGameAction() {
            @Override
            public void update() {
                if (this.isDone) {
                    return;
                }
                this.isDone = true;
                List<AbstractMonster> others = livingEnemies();
                if (!others.remove(monster)) {
                    return;
                }
                AbstractPower theorem = monster.getPower(MasterTheoremPower.POWER_ID);
                if (theorem == null || theorem.amount <= 0) {
                    return;
                }
                int stacks = theorem.amount;
                if (others.isEmpty()) {
                    // Subtract the rounded-down half to round up without overflowing the stack count.
                    applyStacks(monster, copyAllStacks ? stacks : stacks - stacks / 2);
                    return;
                }
                int spread = copyAllStacks ? stacks : stacks / 2;
                if (spread > 0) {
                    for (int i = others.size() - 1; i >= 0; i--) {
                        applyStacks(others.get(i), spread);
                    }
                }
            }

            private void applyStacks(AbstractMonster target, int stacks) {
                addToTop(new ApplyPowerAction(target, player, new MasterTheoremPower(target, player, stacks), stacks));
            }
        });
    }

    @Override
    public void upgrade() {
        if (!this.upgraded) {
            upgradeName();
            this.rawDescription = CardCrawlGame.languagePack.getCardStrings(ID).UPGRADE_DESCRIPTION;
            initializeDescription();
        }
    }
}
