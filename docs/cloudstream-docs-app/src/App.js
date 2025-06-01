import React from 'react';
import './App.css';
import Header from './components/Header';
import Footer from './components/Footer';
import About from './components/About';
import Features from './components/Features';
import Usage from './components/Usage';
import Links from './components/Links';

function App() {
  return (
    <div className="App">
      <Header />
      <main>
        <About />
        <Features />
        <Usage />
        <Links />
      </main>
      <Footer />
    </div>
  );
}

export default App;
