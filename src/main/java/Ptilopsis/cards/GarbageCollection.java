package Ptilopsis.cards;

import Ptilopsis.Ptilopsis;
import Ptilopsis.threads.ThreadNetwork;
import com.megacrit.cardcrawl.actions.AbstractGameAction;
import com.megacrit.cardcrawl.characters.AbstractPlayer;
import com.megacrit.cardcrawl.monsters.AbstractMonster;

public class GarbageCollection extends AbstractPtilopsisCard {
    public static final String ID = Ptilopsis.makeID(GarbageCollection.class.getSimpleName());

    public GarbageCollection() {
        super(ID, 1, CardType.SKILL, CardRarity.COMMON, CardTarget.SELF);
        this.magicNumber = this.baseMagicNumber = 1;
    }

    @Override
    public void use(AbstractPlayer player, AbstractMonster monster) {
        int energy = this.magicNumber;
        addToBot(new AbstractGameAction() {
            @Override
            public void update() {
                if (this.isDone) {
                    return;
                }
                this.isDone = true;
                if (ThreadNetwork.forPlayer(player).destructLeftmost()) {
                    gainEnergy(energy);
                }
                drawCards(player, 1);
            }
        });
    }

    @Override
    public void upgrade() {
        if (!this.upgraded) {
            upgradeName();
            upgradeMagicNumber(1);
        }
    }
}
