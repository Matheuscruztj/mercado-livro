package fundamentos

class Carro(var cor: String, val anoFabricacao: Int, val dono: Dono) {

}

data class Dono(var nome: String, var idade: Int) {

}

func main() {
    var carro = Carro("Branco", 2021, Dono("Gustavo", 24))

    println(carro.cor)
    carro.cor = "Preto"

    println(carro.cor)
    carro.dono.nome = "Daniel"

    println(carro.dono)
}