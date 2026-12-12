package Ptilopsis.cards;

import Ptilopsis.Ptilopsis;
import Ptilopsis.powers.MayerPower;
import Ptilopsis.threads.ThreadNetwork;
import Ptilopsis.threads.effects.MeeboThreadEffect;
import com.megacrit.cardcrawl.actions.AbstractGameAction;
import com.megacrit.cardcrawl.actions.common.ApplyPowerAction;
import com.megacrit.cardcrawl.characters.AbstractPlayer;
import com.megacrit.cardcrawl.monsters.AbstractMonster;

public class Mayer extends AbstractPtilopsisCard {
    public static final String ID = Ptilopsis.makeID(Mayer.class.getSimpleName());

    public Mayer() {
        super(ID, 2, CardType.POWER, CardRarity.RARE, CardTarget.SELF);
    }

    @Override
    public void use(AbstractPlayer player, AbstractMonster monster) {
        addToBot(new AbstractGameAction() {
            @Override
            public void update() {
                ThreadNetwork.forPlayer(player).fillEmptyReadOnlySlots(MeeboThreadEffect::new);
                this.isDone = true;
            }
        });
        addToBot(new ApplyPowerAction(player, player, new MayerPower(player, 1), 1));
    }

    @Override
    public void upgrade() {
        if (!this.upgraded) {
            upgradeName();
            upgradeBaseCost(1);
        }
    }
}
