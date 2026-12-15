package Ptilopsis.cards;

import Ptilopsis.Ptilopsis;
import Ptilopsis.threads.effects.LoneTrailThreadEffect;
import com.megacrit.cardcrawl.actions.common.ApplyPowerAction;
import com.megacrit.cardcrawl.actions.defect.IncreaseMaxOrbAction;
import com.megacrit.cardcrawl.characters.AbstractPlayer;
import com.megacrit.cardcrawl.monsters.AbstractMonster;
import com.megacrit.cardcrawl.powers.FocusPower;

public class Kristen extends AbstractPtilopsisCard {
    public static final String ID = Ptilopsis.makeID(Kristen.class.getSimpleName());

    public Kristen() {
        super(ID, 3, CardType.POWER, CardRarity.RARE, CardTarget.SELF);
        this.magicNumber = this.baseMagicNumber = 2;
    }

    @Override
    public void use(AbstractPlayer player, AbstractMonster monster) {
        addToBot(new IncreaseMaxOrbAction(3));
        addToBot(new ApplyPowerAction(player, player, new FocusPower(player, this.magicNumber)));
        installReadOnlyThread(player, new LoneTrailThreadEffect());
    }

    @Override
    public void upgrade() {
        if (!this.upgraded) {
            upgradeName();
            upgradeBaseCost(2);
            upgradeMagicNumber(1);
        }
    }
}
