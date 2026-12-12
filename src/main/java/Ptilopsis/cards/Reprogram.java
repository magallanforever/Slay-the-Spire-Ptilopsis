package Ptilopsis.cards;

import Ptilopsis.Ptilopsis;
import com.megacrit.cardcrawl.actions.common.ApplyPowerAction;
import com.megacrit.cardcrawl.characters.AbstractPlayer;
import com.megacrit.cardcrawl.monsters.AbstractMonster;
import com.megacrit.cardcrawl.powers.DexterityPower;
import com.megacrit.cardcrawl.powers.FocusPower;
import com.megacrit.cardcrawl.powers.StrengthPower;

public class Reprogram extends AbstractPtilopsisCard {
    public static final String ID = Ptilopsis.makeID("Reprogram");

    public Reprogram() {
        super(ID, 1, CardType.SKILL, CardRarity.UNCOMMON, CardTarget.NONE);
        this.magicNumber = this.baseMagicNumber = 1;
    }

    @Override
    public void use(AbstractPlayer player, AbstractMonster monster) {
        int amount = this.magicNumber;
        addToBot(new ApplyPowerAction(player, player, new FocusPower(player, -amount), -amount));
        addToBot(new ApplyPowerAction(player, player, new StrengthPower(player, amount), amount));
        addToBot(new ApplyPowerAction(player, player, new DexterityPower(player, amount), amount));
    }

    @Override
    public void upgrade() {
        if (!this.upgraded) {
            upgradeName();
            upgradeMagicNumber(1);
        }
    }
}
