const form=document.querySelector("#chat-form");
const input=document.querySelector("#prompt");
const messages=document.querySelector("#messages");
const notice=document.querySelector("#notice");
const deviceResults=document.querySelector("#device-results");
const native=window.JarvisAndroid;
const voiceToggle=document.querySelector("#voice-toggle");
let voiceEnabled=localStorage.getItem("jarvisVoiceEnabled")!=="false";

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
function speak(text){
  if(!voiceEnabled)return;
  if(native){
    native.speak(text);
  }else if("speechSynthesis" in window){
    window.speechSynthesis.cancel();
    const utterance=new SpeechSynthesisUtterance(text);
    utterance.lang="fr-FR";
    window.speechSynthesis.speak(utterance);
  }
}
function demoReply(text){
  const t=text.toLowerCase();
  if(t.includes("présente")||t.includes("qui es-tu")) return "Je suis Jarvis, ton assistant personnel en construction. Pour le moment, cette interface est une démonstration : mon moteur IA sera connecté ensuite.";
  if(t.includes("fonction")) return "Je peux dicter et prononcer mes réponses, ouvrir les applications de ton choix et lire les notifications si tu actives cette autorisation Android.";
  return "J'ai bien reçu ton message. La connexion à un véritable modèle d'intelligence artificielle sera ajoutée à l'étape suivante.";
}
form.addEventListener("submit",e=>{
  e.preventDefault();const value=input.value.trim();if(!value)return;
  addMessage(value,"user");input.value="";
  setTimeout(()=>{
    const reply=demoReply(value);
    addMessage(reply,"assistant");
    speak(reply);
  },350);
});
document.querySelectorAll(".suggestion").forEach(b=>b.addEventListener("click",()=>{input.value=b.dataset.prompt;form.requestSubmit()}));

function showDeviceMessage(text){
  deviceResults.replaceChildren();
  const message=document.createElement("p");
  message.textContent=text;
  deviceResults.append(message);
}
voiceToggle.setAttribute("aria-pressed",String(voiceEnabled));
voiceToggle.textContent=`Voix : ${voiceEnabled?"activée":"désactivée"}`;
voiceToggle.addEventListener("click",()=>{
  voiceEnabled=!voiceEnabled;
  localStorage.setItem("jarvisVoiceEnabled",String(voiceEnabled));
  voiceToggle.setAttribute("aria-pressed",String(voiceEnabled));
  voiceToggle.textContent=`Voix : ${voiceEnabled?"activée":"désactivée"}`;
  if(!voiceEnabled&&"speechSynthesis" in window)window.speechSynthesis.cancel();
});
document.querySelector("#apps-button").addEventListener("click",()=>{
  if(!native){showDeviceMessage("L’ouverture des applications est disponible dans la version Android native.");return}
  try{
    const apps=JSON.parse(native.getLaunchableApps());
    deviceResults.replaceChildren();
    if(!apps.length){showDeviceMessage("Aucune application lançable n’a été trouvée.");return}
    const list=document.createElement("div");
    list.className="app-list";
    for(const app of apps){
      const button=document.createElement("button");
      button.className="tool-button app-launch";
      button.type="button";
      button.textContent=app.label;
      button.addEventListener("click",()=>{
        if(!native.launchApp(app.packageName))showDeviceMessage("Cette application ne peut pas être ouverte.");
      });
      list.append(button);
    }
    deviceResults.append(list);
  }catch(error){
    showDeviceMessage("Impossible de charger la liste des applications.");
  }
});
document.querySelector("#notification-settings").addEventListener("click",()=>{
  if(!native){showDeviceMessage("L’accès aux notifications est disponible dans la version Android native.");return}
  native.openNotificationSettings();
});
document.querySelector("#notifications-button").addEventListener("click",()=>{
  if(!native){showDeviceMessage("La lecture des notifications est disponible dans la version Android native.");return}
  try{
    const result=JSON.parse(native.getActiveNotifications());
    if(!result.enabled){showDeviceMessage("Active d’abord l’accès aux notifications dans les paramètres Android.");return}
    deviceResults.replaceChildren();
    if(!result.items.length){showDeviceMessage("Aucune notification active.");return}
    const list=document.createElement("div");
    list.className="notification-list";
    for(const notification of result.items){
      const item=document.createElement("article");
      item.className="notification-item";
      const title=document.createElement("strong");
      title.textContent=notification.title||notification.app;
      const text=document.createElement("p");
      text.textContent=notification.text||"";
      item.append(title,text);
      list.append(item);
    }
    deviceResults.append(list);
  }catch(error){
    showDeviceMessage("Impossible de lire les notifications.");
  }
});

const mic=document.querySelector("#mic");
const SpeechRecognition=window.SpeechRecognition||window.webkitSpeechRecognition;
if(native){
  mic.addEventListener("click",()=>native.listen());
}else if(SpeechRecognition){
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

window.onNativeSpeechResult=text=>{input.value=text;input.focus();notice.textContent="Dictée terminée."};
window.onNativeSpeechError=message=>{notice.textContent=message};

if("serviceWorker" in navigator && location.protocol.startsWith("http")){
  window.addEventListener("load",()=>navigator.serviceWorker.register("./sw.js").catch(()=>{}));
}
