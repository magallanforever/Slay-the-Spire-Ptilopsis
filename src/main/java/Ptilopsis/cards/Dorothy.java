package Ptilopsis.cards;

import Ptilopsis.Ptilopsis;
import Ptilopsis.threads.effects.ResonanceDeviceThreadEffect;
import com.megacrit.cardcrawl.characters.AbstractPlayer;
import com.megacrit.cardcrawl.monsters.AbstractMonster;

public class Dorothy extends AbstractPtilopsisCard {
    public static final String ID = Ptilopsis.makeID(Dorothy.class.getSimpleName());

    public Dorothy() {
        super(ID, 1, CardType.SKILL, CardRarity.RARE, CardTarget.SELF);
        this.magicNumber = this.baseMagicNumber = 1;
    }

    @Override
    public void use(AbstractPlayer player, AbstractMonster monster) {
        for (int i = 0; i < this.magicNumber; i++) {
            installReadOnlyThread(player, new ResonanceDeviceThreadEffect());
        }
    }

    @Override
    public void upgrade() {
        if (!this.upgraded) {
            upgradeName();
            upgradeMagicNumber(1);
        }
    }
}
