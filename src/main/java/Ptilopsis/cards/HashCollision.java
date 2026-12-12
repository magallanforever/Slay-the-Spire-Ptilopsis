package Ptilopsis.cards;

import Ptilopsis.Ptilopsis;
import com.megacrit.cardcrawl.actions.AbstractGameAction;
import com.megacrit.cardcrawl.characters.AbstractPlayer;
import com.megacrit.cardcrawl.dungeons.AbstractDungeon;
import com.megacrit.cardcrawl.monsters.AbstractMonster;
import java.util.List;

public class HashCollision extends AbstractPtilopsisCard {
    public static final String ID = Ptilopsis.makeID(HashCollision.class.getSimpleName());

    public HashCollision() {
        super(ID, 1, CardType.ATTACK, CardRarity.COMMON, CardTarget.ENEMY);
        this.damage = this.baseDamage = 6;
        this.magicNumber = this.baseMagicNumber = 1;
    }

    @Override
    public void use(AbstractPlayer player, AbstractMonster monster) {
        dealDamage(player, monster, AbstractGameAction.AttackEffect.SLASH_DIAGONAL);
        addToBot(new ActivateEncryptionAction(player, this.magicNumber));
    }

    @Override
    public void upgrade() {
        if (!this.upgraded) {
            upgradeName();
            upgradeDamage(2);
            upgradeMagicNumber(1);
        }
    }

    private static final class ActivateEncryptionAction extends AbstractGameAction {
        private final AbstractPlayer player;

        private ActivateEncryptionAction(AbstractPlayer player, int remaining) {
            this.player = player;
            this.amount = remaining;
        }

        @Override
        public void update() {
            if (this.isDone) {
                return;
            }
            this.isDone = true;
            if (this.player.isDeadOrEscaped() || this.amount <= 0) {
                return;
            }
            List<AbstractMonster> living = livingEnemies();
            if (living.isEmpty()) {
                return;
            }
            AbstractMonster target = living.get(AbstractDungeon.cardRandomRng.random(0, living.size() - 1));
            new ThreadEffectCard(ThreadEffectCard.Effect.ENCRYPTION, 1).use(this.player, target);
            // The token queues damage and growth before the next activation reads combat state.
            if (this.amount > 1) {
                addToBot(new ActivateEncryptionAction(this.player, this.amount - 1));
            }
        }
    }
}
