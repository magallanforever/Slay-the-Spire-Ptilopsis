package Ptilopsis.cards;

import Ptilopsis.Ptilopsis;
import Ptilopsis.actions.ApplyMasterTheoremAction;
import Ptilopsis.powers.MasterTheoremPower;
import com.megacrit.cardcrawl.actions.AbstractGameAction;
import com.megacrit.cardcrawl.characters.AbstractPlayer;
import com.megacrit.cardcrawl.core.CardCrawlGame;
import com.megacrit.cardcrawl.monsters.AbstractMonster;
import com.megacrit.cardcrawl.powers.AbstractPower;
import java.util.List;

public class RecursiveSpread extends AbstractPtilopsisCard {
    public static final String ID = Ptilopsis.makeID(RecursiveSpread.class.getSimpleName());

    public RecursiveSpread() {
        super(ID, 1, CardType.SKILL, CardRarity.UNCOMMON, CardTarget.ENEMY);
        this.tags.add(PtilopsisCardTags.ALGORITHM);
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
                    addToTop(new ApplyMasterTheoremAction(player, monster, copyAllStacks ? stacks : stacks - stacks / 2));
                    return;
                }
                int spread = copyAllStacks ? stacks : stacks / 2;
                for (int i = others.size() - 1; i >= 0; i--) {
                    addToTop(new ApplyMasterTheoremAction(player, others.get(i), spread));
                }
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
