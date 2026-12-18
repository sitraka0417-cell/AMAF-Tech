// OPTIONNEL : notification instantanée pour les filazana maika.
// Nécessite le plan Blaze de Firebase et "firebase deploy --only functions".
// Sans cela, l'app vérifie quand même les filazana maika toutes les ~15 minutes dès qu'il y a internet.
const { onDocumentCreated } = require("firebase-functions/v2/firestore");
const admin = require("firebase-admin");
admin.initializeApp();

exports.sendUrgent = onDocumentCreated("urgent/{id}", async (event) => {
  const d = event.data.data() || {};
  await admin.messaging().send({
    topic: "maika",
    data: {
      id: event.params.id,
      title: String(d.reason || "Filazana maika"),
      body: String(d.content || ""),
      createdAt: String(d.createdAt || Date.now()),
    },
    android: { priority: "high" },
  });
});
