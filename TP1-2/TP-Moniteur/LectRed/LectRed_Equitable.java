// Time-stamp: <11 oct 2024 08:19 Philippe Queinnec>

import java.util.concurrent.locks.Condition;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;
import Synchro.Assert;

/** Lecteurs/rédacteurs
 * stratégie d'ordonnancement: priorité aux lecteurs,
 * implantation: avec un moniteur. */
public class LectRed_Equitable implements LectRed
{
    /** Verrou support du moniteur */
    private Lock mon;

    /** Redacteur actuellement occupées. */
    private boolean redacteur;

    /** Redacteur actuellement en attente. */
    private boolean redacteurAttente;

    /** Nombre de lecteurs actuellement occupées. */
    private int nbLecteurs;

    /** Variables conditions du moniteur */
    private Condition attenteLecteur;
    private Condition attenteRedacteur;

    public LectRed_Equitable() {
        this.mon = new ReentrantLock();
        this.attenteLecteur = mon.newCondition();
        this.attenteRedacteur = mon.newCondition();
        this.nbLecteurs = 0;
        this.redacteur = false;
        this.redacteurAttente = false;
    }

    public void demanderLecture() throws InterruptedException {
        mon.lock();
        while(redacteur){
            attenteLecteur.await();
        }
        nbLecteurs++;
        mon.unlock();
    }

    public void terminerLecture() throws InterruptedException {
        mon.lock();
        nbLecteurs--;
        if (redacteurAttente | nbLecteurs == 0){
            attenteRedacteur.signal();
        } else {
            attenteLecteur.signal();
        }
        mon.unlock();
    }

    public void demanderEcriture() throws InterruptedException {
        mon.lock();
        while(redacteur | nbLecteurs>0){
            redacteurAttente = true;
            attenteRedacteur.await();
        }
        redacteur = true;
        redacteurAttente = false;
        mon.unlock();
    }

    public void terminerEcriture() throws InterruptedException {
        mon.lock();
        redacteur = false;
        attenteLecteur.signalAll();
        attenteRedacteur.signal();
        mon.unlock();
    }

    public String nomStrategie() {
        return "Stratégie: Equitable";
    }
}
