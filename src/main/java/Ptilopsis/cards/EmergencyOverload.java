package Ptilopsis.cards;

import Ptilopsis.Ptilopsis;
import Ptilopsis.threads.ThreadFunction;
import Ptilopsis.threads.effects.EmergencyOverloadThreadEffect;

public class EmergencyOverload extends AbstractThreadEffectCard {
    public static final String ID = Ptilopsis.makeID("EmergencyOverload");

    public EmergencyOverload() {
        super(ID, 1, CardRarity.UNCOMMON);
        this.baseBlock = this.block = 15;
    }

    @Override
    protected ThreadFunction createThreadEffect() {
        return new EmergencyOverloadThreadEffect(this.name, this.baseBlock);
    }

    @Override
    public void upgrade() {
        if (!this.upgraded) {
            upgradeName();
            upgradeBlock(5);
        }
    }
}
