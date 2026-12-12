package Ptilopsis.cards;

import Ptilopsis.Ptilopsis;
import Ptilopsis.actions.GenerateDiscountedPowersAction;
import Ptilopsis.powers.DelayCompensationPower;
import com.megacrit.cardcrawl.actions.common.ApplyPowerAction;
import com.megacrit.cardcrawl.characters.AbstractPlayer;
import com.megacrit.cardcrawl.monsters.AbstractMonster;

public class DelayCompensation extends AbstractPtilopsisCard {
    public static final String ID = Ptilopsis.makeID("DelayCompensation");

    public DelayCompensation() {
        super(ID, 1, CardType.SKILL, CardRarity.COMMON, CardTarget.SELF);
        this.exhaust = true;
    }

    @Override
    public void use(AbstractPlayer player, AbstractMonster monster) {
        addToBot(new GenerateDiscountedPowersAction(player, 3));
        addToBot(new ApplyPowerAction(player, player, new DelayCompensationPower(player, 3), 3));
    }

    @Override
    public void upgrade() {
        if (!this.upgraded) {
            upgradeName();
            upgradeBaseCost(0);
        }
    }
}
