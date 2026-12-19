package Ptilopsis.cards;

import Ptilopsis.Ptilopsis;
import Ptilopsis.powers.CipherGrowthPower.Kind;
import com.megacrit.cardcrawl.characters.AbstractPlayer;
import com.megacrit.cardcrawl.monsters.AbstractMonster;

public class Checksum extends AbstractPtilopsisCard {
    public static final String ID = Ptilopsis.makeID(Checksum.class.getSimpleName());

    public Checksum() {
        super(ID, 1, CardType.SKILL, CardRarity.COMMON, CardTarget.SELF);
        this.tags.add(PtilopsisCardTags.ALGORITHM);
        this.block = this.baseBlock = 3;
        this.magicNumber = this.baseMagicNumber = 1;
    }

    @Override
    public void use(AbstractPlayer player, AbstractMonster monster) {
        gainBlock(player);
        addToBot(new ActivateCipherAction(player, Kind.DECRYPTION, this.magicNumber));
    }

    @Override
    public void upgrade() {
        if (!this.upgraded) {
            upgradeName();
            upgradeBlock(2);
            upgradeMagicNumber(1);
        }
    }
}
