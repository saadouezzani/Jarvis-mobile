const form=document.querySelector("#chat-form");
const input=document.querySelector("#prompt");
const messages=document.querySelector("#messages");
const notice=document.querySelector("#notice");

function addMessage(text,who){
  const box=document.createElement("div");
  box.className=`message ${who}`;
  if(who==="assistant"){
    const label=document.createElement("span");label.className="sender";label.textContent="JARVIS";box.append(label);
  } else {
    const label=document.createElement("span");label.className="sender";label.textContent="TOI";box.append(label);
  }
  const p=document.createElement("p");p.textContent=text;box.append(p);messages.append(box);
  box.scrollIntoView({behavior:"smooth",block:"nearest"});
}
function demoReply(text){
  const t=text.toLowerCase();
  if(t.includes("présente")||t.includes("qui es-tu")) return "Je suis Jarvis, ton assistant personnel en construction. Pour le moment, cette interface est une démonstration : mon moteur IA sera connecté ensuite.";
  if(t.includes("fonction")) return "Nous pourrons ajouter la conversation intelligente, la voix, la mémoire synchronisée et des outils. Certaines fonctions nécessiteront une connexion Internet.";
  return "J'ai bien reçu ton message. La connexion à un véritable modèle d'intelligence artificielle sera ajoutée à l'étape suivante.";
}
form.addEventListener("submit",e=>{
  e.preventDefault();const value=input.value.trim();if(!value)return;
  addMessage(value,"user");input.value="";
  setTimeout(()=>addMessage(demoReply(value),"assistant"),350);
});
document.querySelectorAll(".suggestion").forEach(b=>b.addEventListener("click",()=>{input.value=b.dataset.prompt;form.requestSubmit()}));

const mic=document.querySelector("#mic");
const SpeechRecognition=window.SpeechRecognition||window.webkitSpeechRecognition;
if(SpeechRecognition){
  mic.addEventListener("click",()=>{
    const recognition=new SpeechRecognition();recognition.lang="fr-FR";recognition.interimResults=false;
    recognition.onresult=e=>{input.value=e.results[0][0].transcript;input.focus()};
    recognition.onerror=()=>notice.textContent="Micro indisponible. Vérifie l'autorisation du navigateur.";
    recognition.start();notice.textContent="Je t'écoute…";
    recognition.onend=()=>notice.textContent="Prototype local : tes messages restent sur cet appareil.";
  });
}else{
  mic.disabled=true;mic.title="La dictée vocale n'est pas prise en charge par ce navigateur";
}

if("serviceWorker" in navigator && location.protocol.startsWith("http")){
  window.addEventListener("load",()=>navigator.serviceWorker.register("./sw.js").catch(()=>{}));
}
