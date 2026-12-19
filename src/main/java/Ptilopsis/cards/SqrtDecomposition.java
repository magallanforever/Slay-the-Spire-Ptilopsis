package Ptilopsis.cards;

import Ptilopsis.Ptilopsis;
import com.megacrit.cardcrawl.actions.AbstractGameAction;
import com.megacrit.cardcrawl.actions.common.DamageAllEnemiesAction;
import com.megacrit.cardcrawl.characters.AbstractPlayer;
import com.megacrit.cardcrawl.dungeons.AbstractDungeon;
import com.megacrit.cardcrawl.monsters.AbstractMonster;
import java.util.List;

public class SqrtDecomposition extends AbstractPtilopsisCard {
    public static final String ID = Ptilopsis.makeID(SqrtDecomposition.class.getSimpleName());

    public SqrtDecomposition() {
        super(ID, 1, CardType.ATTACK, CardRarity.COMMON, CardTarget.ALL_ENEMY);
        this.tags.add(PtilopsisCardTags.ALGORITHM);
        this.damage = this.baseDamage = 6;
        this.magicNumber = this.baseMagicNumber = 3;
    }

    @Override
    public void applyPowers() {
        refreshDamage(livingEnemies(), null);
    }

    @Override
    public void calculateCardDamage(AbstractMonster monster) {
        refreshDamage(livingEnemies(), monster);
    }

    private void refreshDamage(List<AbstractMonster> living, AbstractMonster target) {
        this.isMultiDamage = false;
        this.multiDamage = null;
        this.magicNumber = this.baseMagicNumber;
        this.isMagicNumberModified = false;
        if (living.size() == 1) {
            super.calculateCardDamage(living.get(0));
        } else {
            super.applyPowers();
        }
        if (living.size() < 2) {
            return;
        }

        // Keep the single-target display while calculating the native damage matrix.
        int singleBaseDamage = this.baseDamage;
        int singleDamage = this.damage;
        boolean singleDamageModified = this.isDamageModified;
        this.isMultiDamage = true;
        this.baseDamage = this.baseMagicNumber;
        try {
            super.calculateCardDamage(target);
        } finally {
            this.baseDamage = singleBaseDamage;
            this.damage = singleDamage;
            this.isDamageModified = singleDamageModified;
        }
        AbstractMonster previewTarget = living.contains(target) ? target : living.get(0);
        int previewIndex = AbstractDungeon.getMonsters().monsters.indexOf(previewTarget);
        this.magicNumber = this.multiDamage[previewIndex];
        this.isMagicNumberModified = this.magicNumber != this.baseMagicNumber;
    }

    @Override
    public void use(AbstractPlayer player, AbstractMonster monster) {
        List<AbstractMonster> living = livingEnemies();
        refreshDamage(living, monster);
        if (this.isMultiDamage) {
            addToBot(new DamageAllEnemiesAction(player, this.multiDamage.clone(), this.damageTypeForTurn,
                    AbstractGameAction.AttackEffect.SLASH_HORIZONTAL));
        } else if (!living.isEmpty()) {
            dealDamage(player, living.get(0), AbstractGameAction.AttackEffect.SLASH_HORIZONTAL);
        }
    }

    @Override
    public void upgrade() {
        if (!this.upgraded) {
            upgradeName();
            upgradeDamage(2);
            upgradeMagicNumber(2);
        }
    }
}
