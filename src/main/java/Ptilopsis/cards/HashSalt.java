package Ptilopsis.cards;

import Ptilopsis.Ptilopsis;
import Ptilopsis.actions.CipherChoiceAction;
import com.megacrit.cardcrawl.characters.AbstractPlayer;
import com.megacrit.cardcrawl.monsters.AbstractMonster;

public class HashSalt extends AbstractPtilopsisCard {
    public static final String ID = Ptilopsis.makeID("HashSalt");

    public HashSalt() {
        super(ID, 1, CardType.SKILL, CardRarity.COMMON, CardTarget.SELF);
        this.tags.add(PtilopsisCardTags.ALGORITHM);
        this.magicNumber = this.baseMagicNumber = 3;
    }

    @Override
    public void use(AbstractPlayer player, AbstractMonster monster) {
        addToBot(new CipherChoiceAction(player, this.magicNumber, CipherChoiceAction.Mode.ACTIVATE));
    }

    @Override
    public void upgrade() {
        if (!this.upgraded) {
            upgradeName();
            upgradeMagicNumber(2);
        }
    }
}
