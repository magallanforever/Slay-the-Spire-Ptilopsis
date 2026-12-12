package Ptilopsis.cards;

import Ptilopsis.Ptilopsis;
import Ptilopsis.powers.RandomFormPower;
import com.megacrit.cardcrawl.actions.common.ApplyPowerAction;
import com.megacrit.cardcrawl.characters.AbstractPlayer;
import com.megacrit.cardcrawl.monsters.AbstractMonster;

public class RandomForm extends AbstractPtilopsisCard {
    public static final String ID = Ptilopsis.makeID("RandomForm");
    private static final int CARDS_PER_TYPE = 2;

    public RandomForm() {
        super(ID, 3, CardType.POWER, CardRarity.RARE, CardTarget.SELF);
    }

    @Override
    public void use(AbstractPlayer player, AbstractMonster monster) {
        addToBot(new ApplyPowerAction(player, player, new RandomFormPower(player, CARDS_PER_TYPE), CARDS_PER_TYPE));
    }

    @Override
    public void upgrade() {
        if (!this.upgraded) {
            upgradeName();
            upgradeBaseCost(2);
        }
    }
}
