const suits = [
  {name: "Spades", symbol: "♠", red: false},
  {name: "Hearts", symbol: "♥", red: true},
  {name: "Diamonds", symbol: "♦", red: true},
  {name: "Clubs", symbol: "♣", red: false}
];
const ranks = ["2", "3", "4", "5", "6", "7", "8", "9", "10", "J", "Q", "K", "A"];
const seats = [
  {id: "you", name: "You", chips: 500, icon: "Y", kind: "human"},
  {id: "bot", name: "Random Bot", chips: 500, icon: "R", kind: "bot"},
  {id: "cautious", name: "Cautious Bot", chips: 500, icon: "C", kind: "bot"}
];
let dealerIndex = 0;
let handNumber = 0;

function newDeck() {
  const deck = suits.flatMap(suit => ranks.map(rank => ({rank, ...suit})));
  for (let index = deck.length - 1; index > 0; index -= 1) {
    const swapIndex = Math.floor(Math.random() * (index + 1));
    [deck[index], deck[swapIndex]] = [deck[swapIndex], deck[index]];
  }
  return deck;
}

function makeCard(card, extra = "") {
  const element = document.createElement("div");
  element.className = `card ${card && card.red ? "red" : ""} ${extra}`;
  if (extra === "empty") return element;
  element.setAttribute("aria-label", `${card.rank} of ${card.name}`);
  element.innerHTML = `<span>${card.rank}</span><span class="suit">${card.symbol}</span>`;
  return element;
}

function renderSeat(seat, role) {
  const element = document.getElementById(`seat-${seat.id}`);
  element.innerHTML = `<div class="avatar ${seat.kind}">${seat.icon}</div>
    <div class="seat-info"><div class="seat-name">${seat.name}</div>
    <div class="seat-meta">${seat.chips} chips</div></div>
    ${seat.kind === "bot" ? '<div class="hidden-cards" role="img" aria-label="Two face-down cards"><span class="mini-card"></span><span class="mini-card"></span></div>' : ""}
    ${role ? `<span class="role-tag">${role}</span>` : ""}`;
}

function dealHand() {
  const deck = newDeck();
  const roles = ["DEALER", "SMALL BLIND", "BIG BLIND"];
  seats.forEach(seat => { seat.hand = []; });
  for (let round = 0; round < 2; round += 1) {
    for (let offset = 1; offset <= seats.length; offset += 1) {
      const seatIndex = (dealerIndex + offset) % seats.length;
      seats[seatIndex].hand.push(deck.pop());
    }
  }
  seats.forEach((seat, index) => renderSeat(seat, roles[(index - dealerIndex + seats.length) % seats.length]));
  const handArea = document.getElementById("your-cards");
  handArea.replaceChildren(...seats[0].hand.map(card => makeCard(card)));
  document.getElementById("your-role").textContent = roles[(0 - dealerIndex + seats.length) % seats.length];
  document.getElementById("community").replaceChildren(...Array.from({length: 5}, () => makeCard(null, "empty")));
  document.getElementById("pot").textContent = "0";
  handNumber += 1;
  document.getElementById("hand-number").textContent = `HAND ${String(handNumber).padStart(2, "0")}`;
  dealerIndex = (dealerIndex + 1) % seats.length;
}

document.getElementById("new-hand-top").addEventListener("click", dealHand);
document.getElementById("new-hand-bottom").addEventListener("click", dealHand);
dealHand();
