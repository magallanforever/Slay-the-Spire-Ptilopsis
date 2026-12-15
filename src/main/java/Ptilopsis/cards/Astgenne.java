package Ptilopsis.cards;

import Ptilopsis.Ptilopsis;
import Ptilopsis.threads.ThreadNetwork;
import com.megacrit.cardcrawl.actions.AbstractGameAction.AttackEffect;
import com.megacrit.cardcrawl.characters.AbstractPlayer;
import com.megacrit.cardcrawl.dungeons.AbstractDungeon;
import com.megacrit.cardcrawl.monsters.AbstractMonster;

public class Astgenne extends AbstractPtilopsisCard {
    public static final String ID = Ptilopsis.makeID(Astgenne.class.getSimpleName());

    public Astgenne() {
        super(ID, 2, CardType.ATTACK, CardRarity.RARE, CardTarget.ALL_ENEMY);
        this.isMultiDamage = true;
        this.damage = this.baseDamage = 10;
        this.magicNumber = this.baseMagicNumber = 3;
    }

    @Override
    public void applyPowers() {
        calculateWithFixedThreads(null, false);
    }

    @Override
    public void calculateCardDamage(AbstractMonster monster) {
        calculateWithFixedThreads(monster, true);
    }

    private void calculateWithFixedThreads(AbstractMonster monster, boolean includeTargetPowers) {
        AbstractPlayer player = AbstractDungeon.player;
        if (player == null || !CombatCardCounter.isCombatActive() || AbstractDungeon.getCurrRoom().monsters == null) {
            this.damage = this.baseDamage;
            this.multiDamage = null;
            this.isDamageModified = false;
            return;
        }

        int originalDamage = this.baseDamage;
        this.baseDamage += ThreadNetwork.fixedThreadCount(player) * this.magicNumber;
        try {
            if (includeTargetPowers) {
                super.calculateCardDamage(monster);
            } else {
                super.applyPowers();
            }
            this.isDamageModified |= this.damage != originalDamage;
        } finally {
            this.baseDamage = originalDamage;
        }
    }

    @Override
    public void use(AbstractPlayer player, AbstractMonster monster) {
        dealDamageToAll(player, AttackEffect.LIGHTNING);
        dealDamageToAll(player, AttackEffect.LIGHTNING);
    }

    @Override
    public void upgrade() {
        if (!this.upgraded) {
            upgradeName();
            upgradeDamage(4);
            upgradeMagicNumber(1);
        }
    }
}
