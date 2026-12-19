package Ptilopsis.powers;

import Ptilopsis.Ptilopsis;
import com.megacrit.cardcrawl.characters.AbstractPlayer;
import com.megacrit.cardcrawl.core.CardCrawlGame;
import com.megacrit.cardcrawl.powers.AbstractPower;

/** Combat-owned growth survives thread replacement; the two counters are independent. */
public class CipherGrowthPower extends AbstractPower {
    public enum Kind {
        ENCRYPTION("EncryptionGrowth"), DECRYPTION("DecryptionGrowth");

        private final String id;
        Kind(String id) { this.id = Ptilopsis.makeID(id); }
        public String powerId() { return this.id; }
    }

    public CipherGrowthPower(AbstractPlayer player, Kind kind, int amount) {
        this.ID = kind.powerId();
        this.name = CardCrawlGame.languagePack.getPowerStrings(this.ID).NAME;
        this.owner = player;
        this.amount = amount;
        this.type = PowerType.BUFF;
        loadRegion(kind == Kind.ENCRYPTION ? "strength" : "dexterity");
        updateDescription();
    }

    @Override
    public void onInitialApplication() {
        // Base cipher value starts at 1 before this power exists, so first +1 growth lands on 2.
        this.amount += 1;
        updateDescription();
    }

    @Override
    public void stackPower(int stackAmount) {
        super.stackPower(stackAmount);
        updateDescription();
    }

    public static int baseValue(AbstractPlayer player, Kind kind) {
        AbstractPower power = player == null ? null : player.getPower(kind.powerId());
        return power == null ? 1 : power.amount;
    }

    @Override
    public void updateDescription() {
        String[] text = CardCrawlGame.languagePack.getPowerStrings(this.ID).DESCRIPTIONS;
        this.description = text[0] + this.amount + text[1];
    }
}
